package com.haugen.redux.datagen;

import com.haugen.redux.content.biome.BiomeCatalog;
import com.haugen.redux.content.drop.DropBlocks;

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
        provider.dropBlocks();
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

    private void dropBlocks() throws IOException {
        var textures = Map.of(
                "pale_hanging_moss", "minecraft:block/hanging_roots",
                "closed_eyeblossom", "minecraft-redux:block/potted_lavender",
                "open_eyeblossom", "minecraft-redux:block/cactus_flower_orange",
                "bush", "minecraft:block/azalea_side",
                "firefly_bush", "minecraft:block/flowering_azalea_side",
                "cactus_flower", "minecraft-redux:block/cactus_flower_pink",
                "short_dry_grass", "minecraft-redux:block/short_golden_grass",
                "tall_dry_grass", "minecraft-redux:block/golden_grass",
                "red_shrub", "minecraft-redux:block/stunted_red_shrub");
        for (var block : DropBlocks.CROSS_MODELS) {
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
            asset("blockstates/" + name, """
                    {"variants":{"":{"model":"minecraft-redux:block/%s"}}}
                    """.formatted(name));
            asset("models/block/" + name, """
                    {"parent":"minecraft:block/cross","textures":{"cross":"%s"}}
                    """.formatted(textures.get(name)));
            asset("models/item/" + name, """
                    {"parent":"minecraft:item/generated","textures":{"layer0":"%s"}}
                    """.formatted(textures.get(name)));
        }
        dropBlockModel("pale_moss_block", "cube_all", "all", "minecraft:block/calcite");
        dropBlockModel("pale_moss_carpet", "carpet", "wool", "minecraft:block/calcite");
        dropBlockModel("potent_sulfur", "cube_all", "all", "minecraft-redux:block/steam_vent_top");
        asset("blockstates/sulfur_spike", """
                {"variants":{"vertical_direction=up":{"model":"minecraft-redux:block/sulfur_spike"},
                "vertical_direction=down":{"model":"minecraft-redux:block/sulfur_spike","x":180}}}
                """);
        asset("models/block/sulfur_spike", """
                {"textures":{"particle":"minecraft:block/yellow_terracotta","surface":"minecraft:block/yellow_terracotta"},
                "elements":[%s,%s,%s]}
                """.formatted(cuboid(4, 0, 4, 12, 6, 12), cuboid(5, 6, 5, 11, 12, 11), cuboid(7, 12, 7, 9, 16, 9)));
        asset("models/item/sulfur_spike", """
                {"parent":"minecraft-redux:block/sulfur_spike"}
                """);
        dropBlockModel("resin_block", "cube_all", "all", "minecraft:block/honeycomb_block");
        creakingHeart();
        resinClump();
        shelfMushroom();
        for (String mob : List.of("creaking", "sulfur_cube")) {
            asset("models/item/" + mob + "_spawn_egg", """
                    {"parent":"minecraft:item/template_spawn_egg"}
                    """);
        }
        for (String egg : List.of("blue_egg", "brown_egg")) {
            asset("models/item/" + egg, """
                    {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:item/egg"}}
                    """);
        }
        tag("item", "minecraft-redux:chicken_eggs", List.of("minecraft:egg", "minecraft-redux:blue_egg", "minecraft-redux:brown_egg"));
        language.addProperty("tag.item.minecraft-redux.chicken_eggs", "Chicken Eggs");
        for (String recipe : List.of("cake", "pumpkin_pie")) {
            var base = resource("/data/minecraft/recipe/" + recipe + ".json");
            save("data/minecraft/recipe/" + recipe + ".json",
                    json(base.toString().replace("\"item\":\"minecraft:egg\"", "\"tag\":\"minecraft-redux:chicken_eggs\"")));
        }
        asset("models/item/sulfur_cube_bucket", """
                {"parent":"minecraft:block/block","textures":{"particle":"minecraft:block/iron_block",
                "surface":"minecraft:block/iron_block","cube":"minecraft:block/honeycomb_block"},
                "elements":[%s,%s,%s,%s,%s,%s]}
                """.formatted(cuboid(3, 1, 3, 13, 3, 13), cuboid(3, 3, 3, 13, 10, 4),
                cuboid(3, 3, 12, 13, 10, 13), cuboid(3, 3, 4, 4, 10, 12), cuboid(12, 3, 4, 13, 10, 12),
                cuboid(5, 3, 5, 11, 12, 11).replace("#surface", "#cube")));
        strawBed();

        var wildflowers = resource("/assets/minecraft/blockstates/pink_petals.json");
        wildflowers.getAsJsonArray("multipart").forEach(part -> {
            var apply = part.getAsJsonObject().getAsJsonObject("apply");
            apply.addProperty("model", apply.get("model").getAsString().replace("minecraft:block/pink_petals",
                    "minecraft-redux:block/wildflowers"));
        });
        save("assets/minecraft-redux/blockstates/wildflowers.json", wildflowers);
        for (int part = 1; part <= 4; part++) {
            asset("models/block/wildflowers_" + part, """
                    {"parent":"minecraft:block/flowerbed_%s","textures":{"flowerbed":"minecraft:block/oxeye_daisy",
                    "stem":"minecraft:block/pink_petals_stem"}}
                    """.formatted(part));
        }
        asset("models/item/wildflowers", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:block/oxeye_daisy"}}
                """);
        var petalLoot = resource("/data/minecraft/loot_table/blocks/pink_petals.json");
        save("data/minecraft-redux/loot_table/blocks/wildflowers.json",
                json(petalLoot.toString().replace("minecraft:pink_petals", "minecraft-redux:wildflowers")));
        var shelfLoot = json(petalLoot.toString().replace("minecraft:pink_petals", "minecraft-redux:shelf_mushroom")
                .replace("flower_amount", "amount"));
        shelfLoot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0)
                .getAsJsonObject().getAsJsonArray("functions").remove(3);
        save("data/minecraft-redux/loot_table/blocks/shelf_mushroom.json", shelfLoot);
        var poplarLeaves = List.of("red_poplar_leaves", "orange_poplar_leaves", "yellow_poplar_leaves");
        for (String leaves : poplarLeaves) {
            dropBlockModel(leaves, "leaves", "all", "minecraft:block/birch_leaves");
            language.addProperty("block.minecraft-redux." + leaves, title(leaves));
        }
        var leafIds = poplarLeaves.stream().map(name -> "minecraft-redux:" + name).toList();
        tag("block", "leaves", leafIds);
        tag("item", "leaves", leafIds);
        tag("block", "mineable/hoe", leafIds);
        var plants = DropBlocks.CROSS_MODELS.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).toString()).toList();
        tag("block", "replaceable_by_trees", plants);
        tag("block", "mineable/hoe", List.of("minecraft-redux:pale_moss_block", "minecraft-redux:pale_moss_carpet"));
        tag("block", "mineable/pickaxe", List.of("minecraft-redux:potent_sulfur", "minecraft-redux:sulfur_spike"));
        tag("block", "mineable/axe", List.of("minecraft-redux:creaking_heart"));
        tag("block", "dirt", List.of("minecraft-redux:pale_moss_block"));
        tag("block", "beds", List.of("minecraft-redux:straw_bed"));
        var flowers = List.of("minecraft-redux:open_eyeblossom", "minecraft-redux:closed_eyeblossom",
                "minecraft-redux:wildflowers", "minecraft-redux:cactus_flower");
        tag("block", "flowers", flowers);
        tag("item", "flowers", flowers);
    }

    private void shelfMushroom() {
        var variants = new JsonObject();
        var elements = new ArrayList<String>();
        for (int amount = 1; amount <= 3; amount++) {
            String model = "shelf_mushroom_" + amount;
            int y = 2 + (amount - 1) * 5;
            elements.add(cuboid(3, y, 8, 13, y + 2, 16));
            asset("models/block/" + model, """
                    {"textures":{"particle":"minecraft:block/brown_mushroom_block",
                    "surface":"minecraft:block/brown_mushroom_block"},"elements":[%s]}
                    """.formatted(String.join(",", elements)));
            addHorizontalVariants(variants, "amount=" + amount, model);
        }
        var state = new JsonObject();
        state.add("variants", variants);
        save("assets/minecraft-redux/blockstates/shelf_mushroom.json", state);
        asset("models/item/shelf_mushroom", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:block/brown_mushroom"}}
                """);
    }

    private void resinClump() {
        var state = json("""
                {"multipart":[
                  {"when":{"north":"true"},"apply":{"model":"minecraft-redux:block/resin_clump"}},
                  {"when":{"east":"true"},"apply":{"model":"minecraft-redux:block/resin_clump","y":90}},
                  {"when":{"south":"true"},"apply":{"model":"minecraft-redux:block/resin_clump","y":180}},
                  {"when":{"west":"true"},"apply":{"model":"minecraft-redux:block/resin_clump","y":270}},
                  {"when":{"up":"true"},"apply":{"model":"minecraft-redux:block/resin_clump","x":270}},
                  {"when":{"down":"true"},"apply":{"model":"minecraft-redux:block/resin_clump","x":90}}
                ]}
                """);
        save("assets/minecraft-redux/blockstates/resin_clump.json", state);
        asset("models/block/resin_clump", """
                {"textures":{"particle":"minecraft:block/honeycomb_block","resin":"minecraft:block/honeycomb_block"},
                "elements":[{"from":[3,4,0],"to":[12,12,0.7],"faces":{"south":{"texture":"#resin"}}},
                {"from":[6,2,0],"to":[10,9,1.1],"faces":{"south":{"texture":"#resin"}}},
                {"from":[2,8,0],"to":[6,13,1.45],"faces":{"south":{"texture":"#resin"}}}]}
                """);
        asset("models/item/resin_clump", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:item/honeycomb"}}
                """);
    }

    private void creakingHeart() {
        var variants = new JsonObject();
        for (boolean active : List.of(false, true)) {
            String name = "creaking_heart" + (active ? "_active" : "");
            asset("models/block/" + name, """
                    {"parent":"minecraft:block/cube_column","textures":{"end":"minecraft:block/stripped_birch_log_top",
                    "side":"%s"}}
                    """.formatted(active ? "minecraft:block/honeycomb_block" : "minecraft:block/stripped_birch_log"));
            for (String axis : List.of("x", "y", "z")) {
                var variant = new JsonObject();
                variant.addProperty("model", "minecraft-redux:block/" + name);
                if (!axis.equals("y")) variant.addProperty("x", 90);
                if (axis.equals("x")) variant.addProperty("y", 90);
                variants.add("active=" + active + ",axis=" + axis, variant);
            }
        }
        var state = new JsonObject();
        state.add("variants", variants);
        save("assets/minecraft-redux/blockstates/creaking_heart.json", state);
        asset("models/item/creaking_heart", """
                {"parent":"minecraft-redux:block/creaking_heart"}
                """);
    }

    private void strawBed() {
        var variants = new JsonObject();
        for (String part : List.of("head", "foot")) {
            addHorizontalVariants(variants, "part=" + part, "straw_bed_" + part);
            String base = cuboid(0, 0, 0, 16, 4, 16);
            String elements = part.equals("head") ? base + "," + cuboid(1, 4, 1, 15, 5, 7) : base;
            asset("models/block/straw_bed_" + part, """
                    {"textures":{"particle":"minecraft:block/hay_block_side","surface":"minecraft:block/hay_block_side"},
                    "elements":[%s]}
                    """.formatted(elements));
        }
        var state = new JsonObject();
        state.add("variants", variants);
        save("assets/minecraft-redux/blockstates/straw_bed.json", state);
        asset("models/item/straw_bed", """
                {"parent":"minecraft-redux:block/straw_bed_head"}
                """);
    }

    private static void addHorizontalVariants(JsonObject variants, String condition, String model) {
        int rotation = 0;
        for (String facing : List.of("north", "east", "south", "west")) {
            var variant = new JsonObject();
            variant.addProperty("model", "minecraft-redux:block/" + model);
            if (rotation != 0) variant.addProperty("y", rotation);
            variants.add("facing=" + facing + "," + condition, variant);
            rotation += 90;
        }
    }

    private static String cuboid(int x, int y, int z, int right, int top, int back) {
        return """
                {"from":[%d,%d,%d],"to":[%d,%d,%d],"faces":{"down":{"texture":"#surface"},"up":{"texture":"#surface"},
                "north":{"texture":"#surface"},"south":{"texture":"#surface"},"west":{"texture":"#surface"},"east":{"texture":"#surface"}}}
                """.formatted(x, y, z, right, top, back);
    }

    private void dropBlockModel(String name, String parent, String key, String texture) {
        asset("blockstates/" + name, """
                {"variants":{"":{"model":"minecraft-redux:block/%s"}}}
                """.formatted(name));
        asset("models/block/" + name, """
                {"parent":"minecraft:block/%s","textures":{"%s":"%s"}}
                """.formatted(parent, key, texture));
        asset("models/item/" + name, """
                {"parent":"minecraft-redux:block/%s"}
                """.formatted(name));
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
