package com.haugen.redux.client;

import com.google.gson.*;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.world.level.block.Block;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;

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
        provider.wood(vanilla);
        provider.biomeTags(vanilla);
        provider.tags.forEach(provider::save);
        provider.language.addProperty("block.minecraft-redux.golden_grass", "Golden Grass");
        provider.save("assets/minecraft-redux/lang/en_us.json", provider.language);
    }
    private void save(String path, JsonObject value) {
        saves.add(DataProvider.saveStable(cache, value, output.getOutputFolder().resolve(path)));
    }
    private static JsonObject json(String source) { return JsonParser.parseString(source).getAsJsonObject(); }
    private void asset(String path, String source) { save("assets/minecraft-redux/" + path + ".json", json(source)); }
    private static String id(Block block) { return BuiltInRegistries.BLOCK.getKey(block).getPath(); }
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
        var plants = new ArrayList<>(List.of("desert_grass", "scorched_grass", "lavender"));
        ReduxBlocks.SUCCULENTS.forEach(plant -> plants.add(id(plant.get())));
        for (String name : plants) {
            asset("blockstates/" + name, "{\"variants\":{\"\":{\"model\":\"minecraft-redux:block/" + name + "\"}}}");
            asset("models/block/" + name, "{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"minecraft-redux:block/" + name + "\"}}");
            String folder = name.equals("scorched_grass") || name.equals("lavender") ? "item" : "block";
            asset("models/item/" + name, "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft-redux:" + folder + "/" + name + "\"}}");
            asset("blockstates/potted_" + name, "{\"variants\":{\"\":{\"model\":\"minecraft-redux:block/potted_" + name + "\"}}}");
            asset("models/block/potted_" + name, "{\"parent\":\"minecraft:block/flower_pot_cross\",\"textures\":{\"plant\":\"minecraft-redux:block/" + name + "\"}}");
            selfDrop(name);
            var pot = resource("/data/minecraft/loot_table/blocks/potted_allium.json");
            save("data/minecraft-redux/loot_table/blocks/potted_" + name + ".json", json(pot.toString().replace("minecraft:allium", "minecraft-redux:" + name)));
            language.addProperty("block.minecraft-redux." + name, title(name));
        }
        asset("blockstates/snapdragon", "{\"variants\":{\"half=lower\":{\"model\":\"minecraft-redux:block/snapdragon_bottom\"},\"half=upper\":{\"model\":\"minecraft-redux:block/snapdragon_top\"}}}");
        for (String half : List.of("bottom", "top")) {
            asset("models/block/snapdragon_" + half, "{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"minecraft-redux:block/snapdragon_" + half + "\"}}");
        }
        asset("models/item/snapdragon", "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft-redux:block/snapdragon_top\"}}");
        save("data/minecraft-redux/loot_table/blocks/snapdragon.json", json(resource("/data/minecraft/loot_table/blocks/rose_bush.json").toString()
                .replace("minecraft:rose_bush", "minecraft-redux:snapdragon")));
        language.addProperty("block.minecraft-redux.snapdragon", "Snapdragon");
        patch("snapdragon", 12, 12);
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
        language.addProperty("item.minecraft-redux.olives", "Olives");
        for (var name : com.haugen.redux.registry.ReduxBiomes.BiomesHashMap.keySet()) language.addProperty("biome.minecraft-redux." + name, title(name));
        asset("models/item/olives", "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft-redux:item/olives\"}}");
        plants.addAll(List.of("golden_grass", "snapdragon", "cattail"));
        tag("block", "replaceable", plants.stream().map(name -> "minecraft-redux:" + name).toList());
        tag("block", "replaceable_by_trees", plants.stream().map(name -> "minecraft-redux:" + name).toList());
        tag("block", "flowers", List.of("minecraft-redux:lavender", "minecraft-redux:snapdragon"));
        tag("item", "flowers", List.of("minecraft-redux:lavender", "minecraft-redux:snapdragon"));
        tag("block", "tall_flowers", List.of("minecraft-redux:snapdragon"));
        tag("item", "tall_flowers", List.of("minecraft-redux:snapdragon"));
        tag("block", "flower_pots", plants.stream().filter(name -> !List.of("golden_grass", "snapdragon", "cattail").contains(name))
                .map(name -> "minecraft-redux:potted_" + name).toList());
    }

    private void patch(String plant, int chance, int tries) {
        save("data/minecraft-redux/worldgen/configured_feature/patch_" + plant + ".json", json("""
                {"type":"minecraft:random_patch","config":{"tries":%d,"xz_spread":5,"y_spread":2,
                "feature":{"feature":{"type":"minecraft:simple_block","config":{"to_place":{
                "type":"minecraft:simple_state_provider","state":{"Name":"minecraft-redux:%s"}}}},
                "placement":[{"type":"minecraft:block_predicate_filter","predicate":{"type":"minecraft:all_of",
                "predicates":[{"type":"minecraft:matching_blocks","blocks":"minecraft:air"},
                {"type":"minecraft:would_survive","state":{"Name":"minecraft-redux:%s"}}]}}]}}}
                """.formatted(tries, plant, plant)));
        save("data/minecraft-redux/worldgen/placed_feature/patch_" + plant + ".json", json("""
                {"feature":"minecraft-redux:patch_%s","placement":[
                {"type":"minecraft:rarity_filter","chance":%d},{"type":"minecraft:in_square"},
                {"type":"minecraft:heightmap","heightmap":"MOTION_BLOCKING_NO_LEAVES"},{"type":"minecraft:biome"}]}
                """.formatted(plant, chance)));
    }

    private void wood(ZipFile vanilla) throws IOException {
        for (var set : List.of(ReduxBlocks.OLIVE, ReduxBlocks.CYPRESS)) {
            language.addProperty("tag.item.minecraft-redux." + set.name + "_logs", title(set.name) + " Logs");
            for (var entry : set.blocks.entrySet()) {
                String name = entry.getKey(), sourceName = name.replace(set.name, "oak");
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
                if (name.equals("olive_leaves")) loot.getAsJsonArray("pools").add(json("""
                        {"rolls":1,"entries":[{"type":"minecraft:item","name":"minecraft-redux:olives"}],
                        "conditions":[{"condition":"minecraft:survives_explosion"},
                        {"condition":"minecraft:random_chance","chance":0.15},
                        {"condition":"minecraft:inverted","term":{"condition":"minecraft:any_of","terms":[
                        {"condition":"minecraft:match_tool","predicate":{"items":"minecraft:shears"}},
                        {"condition":"minecraft:match_tool","predicate":{"predicates":{"minecraft:enchantments":[
                        {"enchantments":"minecraft:silk_touch","levels":{"min":1}}]}}}]}}]}
                        """));
                save("data/minecraft-redux/loot_table/blocks/" + name + ".json", remap(loot, set.name));
                language.addProperty("block.minecraft-redux." + name, title(name));
            }
            for (var entry : vanilla.stream().filter(entry -> (entry.getName().startsWith("data/minecraft/recipe/oak_")
                    || entry.getName().startsWith("data/minecraft/recipe/stripped_oak_")) && entry.getName().endsWith(".json")).toList()) {
                if (entry.getName().endsWith("oak_boat.json") || entry.getName().endsWith("oak_chest_boat.json")) continue;
                try (var reader = new InputStreamReader(vanilla.getInputStream(entry), StandardCharsets.UTF_8)) {
                    String path = entry.getName().replace("data/minecraft/recipe/", "data/minecraft-redux/recipe/").replace("oak", set.name);
                    save(path, remap(JsonParser.parseReader(reader).getAsJsonObject(), set.name));
                }
            }
            for (var entry : vanilla.stream().filter(entry -> entry.getName().startsWith("data/minecraft/advancement/recipes/")
                    && entry.getName().matches(".*/(?:stripped_)?oak_[^/]+\\.json")).toList()) {
                if (entry.getName().endsWith("oak_boat.json") || entry.getName().endsWith("oak_chest_boat.json")) continue;
                try (var reader = new InputStreamReader(vanilla.getInputStream(entry), StandardCharsets.UTF_8)) {
                    save(entry.getName().replace("data/minecraft/advancement/", "data/minecraft-redux/advancement/").replace("oak", set.name),
                            remap(JsonParser.parseReader(reader).getAsJsonObject(), set.name));
                }
            }
            var logs = List.of(set.name + "_log", set.name + "_wood", "stripped_" + set.name + "_log", "stripped_" + set.name + "_wood").stream().map(name -> "minecraft-redux:" + name).toList();
            tag("block", "minecraft-redux:" + set.name + "_logs", logs); tag("item", "minecraft-redux:" + set.name + "_logs", logs);
            tag("block", "logs_that_burn", logs); tag("item", "logs_that_burn", logs);
            tag("block", "mineable/axe", set.blocks.entrySet().stream().filter(entry -> entry.getValue() != set.leaves
                    && entry.getValue() != set.sapling && entry.getValue() != set.pottedSapling).map(entry -> "minecraft-redux:" + entry.getKey()).toList());
            tag("block", "mineable/hoe", List.of("minecraft-redux:" + set.name + "_leaves"));
            tag("block", "flower_pots", List.of("minecraft-redux:potted_" + set.name + "_sapling"));
            tag("item", "signs", List.of("minecraft-redux:" + set.name + "_sign"));
            tag("item", "hanging_signs", List.of("minecraft-redux:" + set.name + "_hanging_sign"));
            for (String kind : List.of("planks", "stairs", "slabs", "fences", "fence_gates", "doors", "trapdoors", "buttons", "pressure_plates", "leaves", "saplings")) {
                String suffix = switch (kind) {case "stairs", "planks", "leaves" -> kind; default -> kind.substring(0, kind.length()-1);};
                if (kind.equals("pressure_plates")) suffix = "pressure_plate";
                String tag = switch(kind) {case "stairs", "slabs", "fences", "doors", "trapdoors", "buttons", "pressure_plates" -> "wooden_" + kind; default -> kind;};
                tag("block", tag, List.of("minecraft-redux:" + set.name + "_" + suffix));
                tag("item", tag, List.of("minecraft-redux:" + set.name + "_" + suffix));
            }
            tag("block", "standing_signs", List.of("minecraft-redux:" + set.name + "_sign"));
            tag("block", "wall_signs", List.of("minecraft-redux:" + set.name + "_wall_sign"));
            tag("block", "ceiling_hanging_signs", List.of("minecraft-redux:" + set.name + "_hanging_sign"));
            tag("block", "wall_hanging_signs", List.of("minecraft-redux:" + set.name + "_wall_hanging_sign"));
        }
    }
    private void biomeTags(ZipFile vanilla) throws IOException {
        Map<String, String> sources = Map.ofEntries(
                Map.entry("marsh", "swamp"), Map.entry("bamboo_wetlands", "mangrove_swamp"),
                Map.entry("golden_wilds", "savanna"), Map.entry("cypress_fields", "forest"),
                Map.entry("blooming_dunes", "desert"), Map.entry("white_cliffs", "stony_shore"),
                Map.entry("prairie", "plains"), Map.entry("alpine_clearings", "meadow"),
                Map.entry("alpine_highlands", "windswept_hills"), Map.entry("tropical_shores", "beach"),
                Map.entry("tropical_woods", "jungle"), Map.entry("tropical_basin", "mangrove_swamp"),
                Map.entry("scorched_dunes", "desert"), Map.entry("grapevine_fields", "savanna"),
                Map.entry("grapevine_shrublands", "savanna_plateau"));
        tag("worldgen/biome", "is_overworld", sources.keySet().stream().sorted().map(name -> "minecraft-redux:" + name).toList());
        String prefix = "data/minecraft/tags/worldgen/biome/";
        for (var entry : vanilla.stream().filter(entry -> entry.getName().startsWith(prefix) && entry.getName().endsWith(".json")).toList()) {
            try (var reader = new InputStreamReader(vanilla.getInputStream(entry), StandardCharsets.UTF_8)) {
                var values = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values");
                var additions = sources.entrySet().stream().filter(source -> values.contains(new JsonPrimitive("minecraft:" + source.getValue())))
                        .map(source -> "minecraft-redux:" + source.getKey()).sorted().toList();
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
        return result;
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
