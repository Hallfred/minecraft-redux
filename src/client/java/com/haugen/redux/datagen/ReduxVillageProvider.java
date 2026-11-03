package com.haugen.redux.datagen;

import com.google.common.hash.Hashing;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;

/** Replaces plains village buildings, preserving weights for authored replacements. */
final class ReduxVillageProvider {
    private static final String PLAINS = "village/plains/";
    private final FabricDataOutput output;
    private final CachedOutput cache;
    private final ArrayList<CompletableFuture<?>> saves;
    private final ZipFile vanilla;
    private final Set<ResourceLocation> appliedReplacements = new HashSet<>();

    private ReduxVillageProvider(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves, ZipFile vanilla) {
        this.output = output;
        this.cache = cache;
        this.saves = saves;
        this.vanilla = vanilla;
    }

    static void generate(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves, ZipFile vanilla) throws IOException {
        new ReduxVillageProvider(output, cache, saves, vanilla).generate();
    }

    private void generate() throws IOException {
        for (String biome : new String[]{"plains", "desert"}) {
            if (ReduxWorldgenRemovalPolicy.INSTANCE.structures().contains(ResourceLocation.withDefaultNamespace("village_" + biome))) continue;
            String path = "data/minecraft/worldgen/structure/village_" + biome + ".json";
            try (var reader = new InputStreamReader(vanilla.getInputStream(vanilla.getEntry(path)), StandardCharsets.UTF_8)) {
                var structure = JsonParser.parseReader(reader).getAsJsonObject();
                structure.addProperty("size", 8);
                structure.addProperty("max_distance_from_center", 112);
                saves.add(DataProvider.saveStable(cache, structure, output.getOutputFolder().resolve(path)));
            }
        }
        var replacements = ReduxWorldgenRemovalPolicy.INSTANCE.structureTemplateReplacements();
        var houseDirectory = FabricLoader.getInstance().getModContainer("minecraft-redux").orElseThrow()
                .findPath("data/minecraft-redux/structure/" + PLAINS + "houses").orElseThrow();
        var additions = new ArrayList<String>();
        try (var files = Files.list(houseDirectory)) {
            for (var file : files.filter(path -> path.toString().endsWith(".nbt")).sorted().toList()) {
                String name = file.getFileName().toString().replaceFirst("\\.nbt$", "");
                String location = "minecraft-redux:" + PLAINS + "houses/" + name;
                if (!name.equals("big_temple") && !name.equals("conjoined_house")
                        && !replacements.containsValue(ResourceLocation.parse(location))) additions.add(location);
            }
        }
        var centers = readPool(PLAINS + "town_centers");
        replaceEntries(centers, false);
        save("minecraft", PLAINS + "town_centers", centers);
        for (boolean zombie : new boolean[]{false, true}) {
            String variant = PLAINS + (zombie ? "zombie/" : "");
            var houses = readPool(variant + "houses");
            replaceEntries(houses, zombie);
            // Keep authored replacements and empty lots; no vanilla building may remain selectable.
            houses.getAsJsonArray("elements").asList().removeIf(entry -> {
                var element = entry.getAsJsonObject().getAsJsonObject("element");
                return element.has("location") && element.get("location").getAsString().startsWith("minecraft:");
            });
            var mossify = new JsonPrimitive(zombie ? "minecraft:zombie_plains" : "minecraft:mossify_10_percent");
            for (String addition : additions) {
                boolean farm = addition.contains("_farm_");
                var processors = farm && !zombie ? new JsonPrimitive("minecraft:farm_plains") : mossify;
                add(houses, building(addition, processors, zombie), farm ? 4 : 2);
            }
            save("minecraft", variant + "houses", houses);

            var streets = readPool(variant + "streets");
            // Wide buildings cannot fit inside the lots reserved by vanilla road bounding boxes.
            // Put their entrance beyond an approach's bounds so they can use the village's free space.
            for (String wideBuilding : new String[]{"big_temple", "conjoined_house"}) {
                boolean temple = wideBuilding.equals("big_temple");
                String poolPath = variant + (temple ? "temples" : "conjoined_houses");
                String poolId = "minecraft-redux:" + poolPath;
                var pool = JsonParser.parseString("{\"fallback\":\"minecraft:empty\",\"elements\":[]}").getAsJsonObject();
                add(pool, building("minecraft-redux:" + PLAINS + "houses/" + wideBuilding, mossify, zombie), 1);
                save("minecraft-redux", poolPath, pool);
                String approach = variant + "streets/" + (temple ? "temple" : wideBuilding) + "_approach";
                saveApproach(approach, poolId);
                var approachElement = element("minecraft-redux:" + approach, mossify);
                approachElement.addProperty("projection", "terrain_matching");
                add(streets, approachElement, 1);
            }
            save("minecraft", variant + "streets", streets);
        }
        var unused = new HashSet<>(replacements.keySet());
        unused.removeAll(appliedReplacements);
        if (!unused.isEmpty()) throw new IOException("Village replacements do not match any vanilla pool entry: " + unused);
    }

    private void replaceEntries(JsonObject pool, boolean zombiePool) throws IOException {
        var replacements = ReduxWorldgenRemovalPolicy.INSTANCE.structureTemplateReplacements();
        for (var entry : pool.getAsJsonArray("elements")) {
            var weighted = entry.getAsJsonObject();
            var element = weighted.getAsJsonObject("element");
            if (!element.has("location")) continue;
            String source = element.get("location").getAsString();
            var original = ResourceLocation.parse(source.replace("/zombie/", "/"));
            var replacement = replacements.get(original);
            if (replacement != null) {
                weighted.add("element", building(replacement.toString(), element.get("processors"), zombiePool || source.contains("/zombie/")));
                appliedReplacements.add(original);
            }
        }
    }

    private JsonObject building(String location, JsonElement processors, boolean zombie) throws IOException {
        var id = ResourceLocation.parse(location);
        String resource = "/data/" + id.getNamespace() + "/structure/" + id.getPath() + ".nbt";
        try (var input = ReduxVillageProvider.class.getResourceAsStream(resource)) {
            if (input == null) throw new FileNotFoundException(resource);
            var template = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
            int version = SharedConstants.getCurrentVersion().getDataVersion().getVersion();
            if (template.getInt("DataVersion") > version) throw new IOException("Convert " + resource + " to Minecraft 1.21.1 first");
            int entranceY = -1;
            String connector = id.getPath().contains("/town_centers/") ? "minecraft:street" : "minecraft:building_entrance";
            for (var tag : template.getList("blocks", Tag.TAG_COMPOUND)) {
                var block = (CompoundTag) tag;
                var nbt = block.getCompound("nbt");
                if (nbt.getString("id").equals("minecraft:jigsaw") && nbt.getString("name").equals(connector)) {
                    entranceY = block.getList("pos", Tag.TAG_INT).getInt(1);
                    break;
                }
            }
            if (entranceY < 0) throw new IOException("Missing " + connector + " connector in " + resource);
            if (zombie) {
                // Shared uploads contain normal-village sockets. Abandoned pieces need abandoned children too.
                for (var tag : template.getList("blocks", Tag.TAG_COMPOUND)) {
                    var nbt = ((CompoundTag) tag).getCompound("nbt");
                    String pool = nbt.getString("pool");
                    if (!pool.startsWith("minecraft:" + PLAINS) || pool.contains("/zombie/")) continue;
                    String abandoned = pool.replace(PLAINS, PLAINS + "zombie/");
                    if (vanilla.getEntry("data/minecraft/worldgen/template_pool/" + abandoned.substring("minecraft:".length()) + ".json") != null)
                        nbt.putString("pool", abandoned);
                }
                location = location.replace(PLAINS, PLAINS + "zombie/");
                saveTemplate(ResourceLocation.parse(location).getPath(), template);
            }
            var element = element(location, processors);
            if (entranceY > 1) {
                element.addProperty("element_type", "minecraft-redux:basement_pool_element");
                element.addProperty("basement_depth", entranceY - 1);
            }
            return element;
        }
    }

    private static JsonObject element(String location, JsonElement processors) {
        var element = new JsonObject();
        element.addProperty("element_type", "minecraft:single_pool_element");
        element.addProperty("location", location);
        element.add("processors", processors.deepCopy());
        element.addProperty("projection", "rigid");
        return element;
    }

    private static void add(JsonObject pool, JsonObject element, int weight) {
        var entry = new JsonObject();
        entry.add("element", element);
        entry.addProperty("weight", weight);
        pool.getAsJsonArray("elements").add(entry);
    }

    private JsonObject readPool(String pool) throws IOException {
        String path = "data/minecraft/worldgen/template_pool/" + pool + ".json";
        // Always start from vanilla so datagen is idempotent.
        var entry = vanilla.getEntry(path);
        if (entry == null) throw new FileNotFoundException(path);
        try (var reader = new InputStreamReader(vanilla.getInputStream(entry), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private void save(String namespace, String path, JsonObject pool) {
        saves.add(DataProvider.saveStable(cache, pool, output.getOutputFolder().resolve("data/" + namespace + "/worldgen/template_pool/" + path + ".json")));
    }

    private void saveApproach(String path, String buildingPool) throws IOException {
        var root = new CompoundTag();
        root.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        root.put("size", ints(5, 2, 7));
        root.put("entities", new ListTag());
        var palette = new ListTag();
        for (String name : new String[]{"air", "dirt_path", "grass_block", "jigsaw", "jigsaw"}) {
            var state = new CompoundTag();
            state.putString("Name", "minecraft:" + name);
            palette.add(state);
        }
        for (int index = 3; index <= 4; index++) {
            var properties = new CompoundTag();
            properties.putString("orientation", index == 3 ? "north_up" : "south_up");
            palette.getCompound(index).put("Properties", properties);
        }
        root.put("palette", palette);
        var blocks = new ListTag();
        for (int x = 0; x < 5; x++) for (int y = 0; y < 2; y++) for (int z = 0; z < 7; z++) {
            var block = new CompoundTag();
            block.put("pos", ints(x, y, z));
            block.putInt("state", y == 0 ? (x >= 1 && x <= 3 ? 1 : 2) : 0);
            if (x == 2 && y == 1 && (z == 0 || z == 6)) {
                boolean street = z == 0;
                block.putInt("state", street ? 3 : 4);
                var jigsaw = new CompoundTag();
                jigsaw.putString("id", "minecraft:jigsaw");
                jigsaw.putString("name", street ? "minecraft:street" : "minecraft:building_entrance");
                jigsaw.putString("target", street ? "minecraft:street" : "minecraft:building_entrance");
                jigsaw.putString("pool", street ? "minecraft:empty" : buildingPool);
                jigsaw.putString("joint", "aligned");
                jigsaw.putString("final_state", "minecraft:air");
                block.put("nbt", jigsaw);
            }
            blocks.add(block);
        }
        root.put("blocks", blocks);
        saveTemplate(path, root);
    }

    private void saveTemplate(String path, CompoundTag root) throws IOException {
        var bytes = new ByteArrayOutputStream();
        NbtIo.writeCompressed(root, bytes);
        var data = bytes.toByteArray();
        cache.writeIfNeeded(output.getOutputFolder().resolve("data/minecraft-redux/structure/" + path + ".nbt"), data, Hashing.sha256().hashBytes(data));
    }

    private static ListTag ints(int... values) {
        var list = new ListTag();
        for (int value : values) list.add(IntTag.valueOf(value));
        return list;
    }
}
