package com.haugen.redux.datagen;

import com.haugen.redux.content.biome.BiomeCatalog;

import com.google.gson.*;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.wood.TreeContent;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

/** Builds models, drops, recipes, and tags around the supplied textures. */
final class ReduxContentProvider {
    private final FabricDataOutput output;
    private final CachedOutput cache;
    private final ArrayList<CompletableFuture<?>> saves;
    private final Set<String> models = new HashSet<>();
    private final Map<String, JsonObject> tags = new LinkedHashMap<>();
    private final JsonObject language = new JsonObject();

    private ReduxContentProvider(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves) {
        this.output = output; this.cache = cache; this.saves = saves;
    }
    static void generate(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves, ZipFile vanilla) throws IOException {
        var provider = new ReduxContentProvider(output, cache, saves);
        provider.plants();
        provider.wood();
        provider.biomeTags(vanilla);
        ReduxVillageProvider.generate(output, cache, saves, vanilla);
        provider.tags.forEach(provider::save);
        provider.save("assets/minecraft-redux/lang/en_us.json", provider.language);
    }
    private void save(String path, JsonObject value) {
        saves.add(DataProvider.saveStable(cache, value, output.getOutputFolder().resolve(path)));
    }
    private static JsonObject json(String source) { return JsonParser.parseString(source).getAsJsonObject(); }
    private void asset(String path, String source) { save("assets/minecraft-redux/" + path + ".json", json(source)); }
    private void selfDrop(String name) {
        save("data/minecraft-redux/loot_table/blocks/" + name + ".json", json("""
                {"type":"minecraft:block","pools":[{"rolls":1,"conditions":[{"condition":"minecraft:survives_explosion"}],
                "entries":[{"type":"minecraft:item","name":"minecraft-redux:NAME"}]}]}
                """.replace("NAME", name)));
    }
    private void tag(String registry, String name, List<String> values) {
        String namespace = name.contains(":") ? name.substring(0, name.indexOf(':')) : "minecraft";
        name = name.substring(name.indexOf(':') + 1);
        String path = "data/" + namespace + "/tags/" + registry + "/" + name + ".json";
        var data = tags.computeIfAbsent(path, key -> json("{\"replace\":false,\"values\":[]}"));
        var array = data.getAsJsonArray("values");
        values.forEach(value -> { if (!array.contains(new JsonPrimitive(value))) array.add(value); });
    }
    private void plants() throws IOException {
        var plants = new ArrayList<>(List.of("golden_grass", "lavender"));
        for (String name : plants) {
            String blockTexture = "minecraft-redux:block/" + name;
            String plantTexture = name.equals("lavender") ? "minecraft-redux:block/potted_lavender" : blockTexture;
            String itemTexture = name.equals("lavender") ? "minecraft-redux:item/" + name : blockTexture;
            if (!name.equals("golden_grass")) {
            asset("blockstates/" + name, "{\"variants\":{\"\":{\"model\":\"minecraft-redux:block/" + name + "\"}}}");
            asset("models/block/" + name, "{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"" + blockTexture + "\"}}");
            asset("models/item/" + name, "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"" + itemTexture + "\"}}");
            }
            asset("blockstates/potted_" + name, "{\"variants\":{\"\":{\"model\":\"minecraft-redux:block/potted_" + name + "\"}}}");
            asset("models/block/potted_" + name, "{\"parent\":\"minecraft:block/flower_pot_cross\",\"textures\":{\"plant\":\"" + plantTexture + "\"}}");
            if (!name.equals("golden_grass")) selfDrop(name);
            var pot = resource("/data/minecraft/loot_table/blocks/potted_allium.json");
            save("data/minecraft-redux/loot_table/blocks/potted_" + name + ".json", json(pot.toString().replace("minecraft:allium", "minecraft-redux:" + name)));
            if (!name.equals("golden_grass")) language.addProperty("block.minecraft-redux." + name, title(name));
        }
        asset("blockstates/cattail", "{\"variants\":{\"half=lower\":{\"model\":\"minecraft-redux:block/cattail_bottom\"},\"half=upper\":{\"model\":\"minecraft-redux:block/cattail_top\"}}}");
        asset("models/block/cattail_bottom", "{\"parent\":\"minecraft:block/tinted_cross\",\"textures\":{\"cross\":\"minecraft-redux:block/cattail_bottom\"}}");
        var upper = resource("/assets/minecraft/models/block/tinted_cross.json");
        var overlay = resource("/assets/minecraft/models/block/cross.json");
        var elements = upper.getAsJsonArray("elements");
        for (var element : overlay.getAsJsonArray("elements")) {
            var copy = element.deepCopy().getAsJsonObject();
            for (var face : copy.getAsJsonObject("faces").entrySet()) face.getValue().getAsJsonObject().addProperty("texture", "#overlay");
            elements.add(copy);
        }
        upper.add("textures", json("{\"cross\":\"minecraft-redux:block/cattail_top\",\"overlay\":\"minecraft-redux:block/cattail_top_overlay\"}"));
        save("assets/minecraft-redux/models/block/cattail_top.json", upper);
        asset("models/item/cattail", "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft-redux:block/cattail_top\",\"layer1\":\"minecraft-redux:block/cattail_top_overlay\"}}");
        var cattailLoot = resource("/data/minecraft/loot_table/blocks/large_fern.json");
        cattailLoot = json(cattailLoot.toString().replace("minecraft:large_fern", "minecraft-redux:cattail").replace("minecraft:fern", "minecraft-redux:cattail"));
        for (var pool : cattailLoot.getAsJsonArray("pools")) {
            // Flowers can be collected directly; keep the paired-half guards from vanilla.
            pool.getAsJsonObject().add("entries", json("{\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"minecraft-redux:cattail\"}]}").get("entries"));
        }
        save("data/minecraft-redux/loot_table/blocks/cattail.json", cattailLoot);
        language.addProperty("block.minecraft-redux.cattail", "Cattail");
        plants.add("cattail");
        tag("block", "replaceable", plants.stream().map(name -> "minecraft-redux:" + name).toList());
        tag("block", "replaceable_by_trees", plants.stream().map(name -> "minecraft-redux:" + name).toList());
        tag("block", "flowers", List.of("minecraft-redux:lavender"));
        tag("item", "flowers", List.of("minecraft-redux:lavender"));
        tag("block", "flower_pots", plants.stream().filter(name -> !name.equals("cattail"))
                .map(name -> "minecraft-redux:potted_" + name).toList());
    }

    private void wood() throws IOException {
        var removal = com.haugen.redux.content.removal.ReduxContentRemovalPolicy.INSTANCE;
        for (var family : com.haugen.redux.content.wood.WoodContent.sets()) {
            var set = family.tree();
            if (set.assets != TreeContent.Assets.OAK_TEMPLATE) continue;
            language.addProperty("tag.item.minecraft-redux." + set.name + "_logs", title(set.name) + " Logs");
            for (var entry : set.parts.entrySet()) {
                if (entry.getKey() == TreeContent.Part.LOG) continue;
                String name = BuiltInRegistries.BLOCK.getKey(entry.getValue()).getPath(), sourceName = entry.getKey().template;
                JsonObject state = resource("/assets/minecraft/blockstates/" + sourceName + ".json");
                copyModels(state, set.name);
                save("assets/minecraft-redux/blockstates/" + name + ".json", remap(state, set.name));
                if (BuiltInRegistries.ITEM.getKey(entry.getValue().asItem()).equals(MinecraftRedux.id(name))) {
                    var item = resource("/assets/minecraft/models/item/" + sourceName + ".json");
                    copyModels(item, set.name);
                    save("assets/minecraft-redux/models/item/" + name + ".json", remap(item, set.name));
                }
                String leafSource = sourceName.equals("oak_leaves") ? "birch_leaves" : sourceName;
                leafSource = leafSource.replace("_wall_sign", "_sign").replace("_wall_hanging_sign", "_hanging_sign");
                var loot = resource("/data/minecraft/loot_table/blocks/" + leafSource + ".json");
                if (sourceName.equals("oak_leaves")) loot = json(loot.toString().replace("birch", "oak"));
                if (!removal.removesBlock(entry.getValue()))
                    save("data/minecraft-redux/loot_table/blocks/" + name + ".json", remap(loot, set.name));
                language.addProperty("block.minecraft-redux." + name, title(name));
            }
            var logs = List.of("minecraft-redux:" + set.name + "_log");
            tag("block", "minecraft-redux:" + set.name + "_logs", logs); tag("item", "minecraft-redux:" + set.name + "_logs", logs);
            tag("block", "logs_that_burn", logs); tag("item", "logs_that_burn", logs);
            tag("block", "mineable/axe", logs);
            tag("block", "mineable/hoe", List.of("minecraft-redux:" + set.name + "_leaves"));
            tag("block", "flower_pots", List.of("minecraft-redux:potted_" + set.name + "_sapling"));
            for (String kind : List.of("leaves", "saplings")) {
                String suffix = kind.equals("saplings") ? "sapling" : kind;
                tag("block", kind, List.of("minecraft-redux:" + set.name + "_" + suffix));
                tag("item", kind, List.of("minecraft-redux:" + set.name + "_" + suffix));
            }
        }
    }
    private void biomeTags(ZipFile vanilla) throws IOException {
        var definitions = BiomeCatalog.entries();
        var ids = definitions.keySet().stream().map(Object::toString).sorted().toList();
        tag("worldgen/biome", "is_overworld", ids);
        tag("worldgen/biome", "minecraft-redux:all_biomes", ids);
        definitions.forEach((id, definition) -> definition.tags().forEach(name ->
                tag("worldgen/biome", name, List.of(id.toString()))));
        String prefix = "data/minecraft/tags/worldgen/biome/";
        for (var entry : vanilla.stream().filter(entry -> entry.getName().startsWith(prefix) && entry.getName().endsWith(".json")).toList()) {
            try (var reader = new InputStreamReader(vanilla.getInputStream(entry), StandardCharsets.UTF_8)) {
                var values = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values");
                var additions = definitions.entrySet().stream().filter(definition -> values.contains(new JsonPrimitive(definition.getValue().vanillaSource().toString())))
                        .map(definition -> definition.getKey().toString()).sorted().toList();
                if (!additions.isEmpty()) tag("worldgen/biome", entry.getName().substring(prefix.length(), entry.getName().length() - 5), additions);
            }
        }
    }
    private static String title(String value) {
        return Arrays.stream(value.split("_")).map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1)).collect(java.util.stream.Collectors.joining(" "));
    }
    private static JsonObject resource(String path) throws IOException {
        try (var input = ReduxContentProvider.class.getResourceAsStream(path)) {
            if (input == null) throw new FileNotFoundException(path);
            try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) { return JsonParser.parseReader(reader).getAsJsonObject(); }
        }
    }
    private static JsonObject remap(JsonObject source, String wood) {
        var result = json(source.toString().replace("minecraft:block/oak", "minecraft-redux:block/" + wood).replace("minecraft:item/oak", "minecraft-redux:item/" + wood)
                .replace("minecraft:oak", "minecraft-redux:" + wood).replace("minecraft:stripped_oak", "minecraft-redux:stripped_" + wood)
                .replace("minecraft:block/potted_oak", "minecraft-redux:block/potted_" + wood)
                .replace("minecraft:block/stripped_oak", "minecraft-redux:block/stripped_" + wood));
        if (result.has("textures")) for (var entry : result.getAsJsonObject("textures").entrySet()) {
            String value = entry.getValue().getAsString();
            if (value.equals("minecraft-redux:block/stripped_" + wood + "_log")) entry.setValue(new JsonPrimitive("minecraft-redux:block/" + wood + "_planks"));
            if (value.equals("minecraft-redux:block/stripped_" + wood + "_log_top")) entry.setValue(new JsonPrimitive("minecraft-redux:block/" + wood + "_log_top"));
        }
        return MaterialTextures.relocate(result);
    }
    private void copyModels(JsonElement element, String wood) throws IOException {
        if (element.isJsonArray()) { for (var child : element.getAsJsonArray()) copyModels(child, wood); }
        else if (element.isJsonObject()) { for (var entry : element.getAsJsonObject().entrySet()) if (!entry.getKey().equals("textures")) copyModels(entry.getValue(), wood); }
        else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String ref = element.getAsString();
            if ((ref.startsWith("minecraft:block/oak_") || ref.startsWith("minecraft:block/potted_oak_") || ref.startsWith("minecraft:block/stripped_oak_")) && models.add(wood + ref)) {
                var model = resource("/assets/minecraft/models/" + ref.substring(10) + ".json");
                copyModels(model, wood);
                String name = ref.substring("minecraft:block/".length()).replace("oak", wood);
                save("assets/minecraft-redux/models/block/" + name + ".json", remap(model, wood));
            }
        }
    }
}
