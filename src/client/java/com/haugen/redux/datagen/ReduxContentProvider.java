package com.haugen.redux.datagen;

import com.haugen.redux.content.biome.BiomeCatalog;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.block.CreakingHeartBlock.HeartState;

import com.google.gson.*;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.wood.TreeContent;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.Direction;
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

    private void paleMossCarpet() {
        asset("models/block/pale_moss_carpet", """
                {"parent":"minecraft:block/carpet","textures":{"wool":"minecraft-redux:block/pale_moss_carpet"}}
                """);
        for (String size : List.of("small", "tall")) {
            int height = size.equals("small") ? 10 : 16;
            asset("models/block/pale_moss_carpet_side_" + size, """
                    {"textures":{"side":"minecraft-redux:block/pale_moss_carpet_side_%s","particle":"#side"},
                    "elements":[{"from":[0,0,0],"to":[16,%d,1],"faces":{
                    "north":{"texture":"#side","uv":[0,%d,16,16]},
                    "south":{"texture":"#side","uv":[0,%d,16,16]}}}]}
                    """.formatted(size, height, 16 - height, 16 - height));
        }
        JsonArray multipart = new JsonArray();
        addMultipart(multipart, "bottom", "true", "minecraft-redux:block/pale_moss_carpet", 0);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int rotation = switch (side) {
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            for (String height : List.of("low", "tall")) {
                addMultipart(multipart, side.getName(), height,
                        "minecraft-redux:block/pale_moss_carpet_side_" + (height.equals("low") ? "small" : "tall"),
                        rotation);
            }
        }
        JsonObject state = new JsonObject();
        state.add("multipart", multipart);
        save("assets/minecraft-redux/blockstates/pale_moss_carpet.json", state);
        asset("models/item/pale_moss_carpet", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft-redux:block/pale_moss_carpet"}}
                """);
    }

    private static void addMultipart(JsonArray multipart, String property, String value, String model, int rotation) {
        JsonObject when = new JsonObject();
        when.addProperty(property, value);
        JsonObject apply = new JsonObject();
        apply.addProperty("model", model);
        if (rotation != 0) {
            apply.addProperty("y", rotation);
            apply.addProperty("uvlock", true);
        }
        JsonObject part = new JsonObject();
        part.add("when", when);
        part.add("apply", apply);
        multipart.add(part);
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
        var plants = new ArrayList<>(List.of("golden_grass"));
        for (String name : plants) {
            String blockTexture = "minecraft-redux:block/" + name;
            String plantTexture = blockTexture;
            String itemTexture = blockTexture;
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
                "open_eyeblossom", "minecraft-redux:block/open_eyeblossom",
                "closed_eyeblossom", "minecraft-redux:block/closed_eyeblossom",
                "bush", "minecraft-redux:block/bush",
                "firefly_bush", "minecraft-redux:block/firefly_bush",
                "cactus_flower", "minecraft-redux:block/cactus_flower",
                "short_dry_grass", "minecraft-redux:block/short_golden_grass",
                "red_shrub", "minecraft-redux:block/red_shrub");
        for (var block : DropBlocks.CROSS_MODELS) {
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (name.equals("pale_hanging_moss")) continue;
            asset("blockstates/" + name, """
                    {"variants":{"":{"model":"minecraft-redux:block/%s"}}}
                    """.formatted(name));
            if (name.equals("open_eyeblossom")) {
                emissiveCross(name, "minecraft-redux:block/open_eyeblossom", "minecraft-redux:block/open_eyeblossom_emissive");
            } else if (name.equals("firefly_bush")) {
                emissiveCross(name, "minecraft-redux:block/firefly_bush", "minecraft-redux:block/firefly_bush_emissive");
            } else {
                String parent = name.equals("bush") ? "tinted_cross" : "cross";
                asset("models/block/" + name, """
                        {"parent":"minecraft:block/%s","textures":{"cross":"%s"}}
                        """.formatted(parent, textures.get(name)));
            }
            asset("models/item/" + name, """
                    {"parent":"minecraft:item/generated","textures":{"layer0":"%s"}}
                    """.formatted(name.equals("firefly_bush") ? "minecraft-redux:item/firefly_bush" : textures.get(name)));
        }
        hangingMoss();
        dropBlockModel("pale_moss_block", "cube_all", "all", "minecraft-redux:block/pale_moss_block");
        paleMossCarpet();
        dropBlockModel("potent_sulfur", "cube_all", "all", "minecraft-redux:block/potent_sulfur");
        var spikeVariants = new JsonObject();
        var spikeThicknesses = List.of("base", "frustum", "middle", "tip", "tip_merge");
        var spikeBlockstate = new JsonObject();
        for (String thickness : spikeThicknesses) {
            for (String direction : List.of("up", "down")) {
                String modelName = "sulfur_spike_" + direction + "_" + thickness;
                JsonObject variant = new JsonObject();
                variant.addProperty("model", "minecraft-redux:block/" + modelName);
                spikeVariants.add("thickness=" + thickness + ",vertical_direction=" + direction, variant);
                asset("models/block/" + modelName, """
                        {"parent":"minecraft:block/pointed_dripstone",
                        "textures":{"cross":"minecraft-redux:block/sulfur_spike_%s_%s"}}
                        """.formatted(direction, thickness));
            }
        }
        spikeBlockstate.add("variants", spikeVariants);
        save("assets/minecraft-redux/blockstates/sulfur_spike.json", spikeBlockstate);
        asset("models/item/sulfur_spike", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft-redux:item/sulfur_spike"}}
                """);
        dropBlockModel("resin_block", "cube_all", "all", "minecraft-redux:block/resin_block");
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
                    {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft-redux:item/%s"}}
                    """.formatted(egg));
        }
        tag("item", "minecraft-redux:chicken_eggs", List.of("minecraft:egg", "minecraft-redux:blue_egg", "minecraft-redux:brown_egg"));
        language.addProperty("tag.item.minecraft-redux.chicken_eggs", "Chicken Eggs");
        for (String recipe : List.of("cake", "pumpkin_pie")) {
            var base = resource("/data/minecraft/recipe/" + recipe + ".json");
            save("data/minecraft/recipe/" + recipe + ".json",
                    json(base.toString().replace("\"item\":\"minecraft:egg\"", "\"tag\":\"minecraft-redux:chicken_eggs\"")));
        }
        asset("models/item/sulfur_cube_bucket", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft-redux:item/sulfur_cube_bucket"}}
                """);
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
                    {"parent":"minecraft:block/flowerbed_%s","textures":{"flowerbed":"minecraft-redux:block/wildflowers",
                    "stem":"minecraft-redux:block/wildflowers_stem"}}
                    """.formatted(part));
        }
        asset("models/item/wildflowers", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft-redux:block/wildflowers"}}
                """);
        var petalLoot = resource("/data/minecraft/loot_table/blocks/pink_petals.json");
        save("data/minecraft-redux/loot_table/blocks/wildflowers.json",
                json(petalLoot.toString().replace("minecraft:pink_petals", "minecraft-redux:wildflowers")));
        save("data/minecraft-redux/loot_table/blocks/shelf_mushroom.json", json("""
                {"type":"minecraft:block","pools":[{"rolls":1.0,"entries":[{"type":"minecraft:item",
                "name":"minecraft-redux:shelf_mushroom","functions":[{"function":"minecraft:set_count","count":2,
                "conditions":[{"condition":"minecraft:block_state_property","block":"minecraft-redux:shelf_mushroom",
                "properties":{"age":"1"}}]},{"function":"minecraft:explosion_decay"}]}]}]}
                """));
        var poplarLeaves = List.of("red_poplar_leaves", "orange_poplar_leaves", "yellow_poplar_leaves");
        for (String leaves : poplarLeaves) {
            dropBlockModel(leaves, "leaves", "all", "minecraft-redux:block/" + leaves);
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
        for (int stage = 0; stage <= 1; stage++) {
            String texture = "minecraft-redux:block/shelf_mushroom_stage" + stage;
            JsonObject model = new JsonObject();
            model.addProperty("gui_light", "front");
            JsonObject textures = new JsonObject();
            textures.addProperty("particle", "minecraft-redux:block/shelf_mushroom_particle");
            textures.addProperty("cap", texture);
            model.add("textures", textures);
            JsonArray elements = new JsonArray();
            if (stage == 0) {
                elements.add(shelfElement(new int[]{3, 9, 9}, new int[]{13, 11, 16}, "cap",
                        new double[][]{{5, 2, 10, 3}, {5, 0, 8.5, 1}, {5, 3, 10, 4},
                                {5, 1, 8.5, 2}, {5, 3.5, 0, 0}, {5, 3.5, 0, 7}}));
                elements.add(shelfElement(new int[]{5, 8, 12}, new int[]{11, 9, 16}, "cap",
                        new double[][]{{5, 5, 8, 5.5}, {5, 4, 7, 4.5}, {5, 5.5, 8, 6},
                                {5, 4.5, 7, 5}, {3, 9, 0, 7}, {3, 9, 0, 11}}));
            } else {
                elements.add(shelfElement(new int[]{1, 8, 6}, new int[]{15, 11, 16}, "cap",
                        new double[][]{{7, 3, 14, 4.5}, {7, 0, 12, 1.5}, {7, 4.5, 14, 6},
                                {7, 1.5, 12, 3}, {7, 5, 0, 0}, {7, 5, 0, 10}}));
                elements.add(shelfElement(new int[]{4, 6, 10}, new int[]{12, 8, 16}, "cap",
                        new double[][]{{4, 12, 8, 13}, {4, 10, 7, 11}, {4, 13, 8, 14},
                                {4, 11, 7, 12}, {4, 13, 0, 10}, {4, 13, 0, 16}}));
            }
            model.add("elements", elements);
            save("assets/minecraft-redux/models/block/shelf_mushroom_stage" + stage + ".json", model);
            addHorizontalVariants(variants, "age=" + stage, "shelf_mushroom_stage" + stage, 0);
        }
        var state = new JsonObject();
        state.add("variants", variants);
        save("assets/minecraft-redux/blockstates/shelf_mushroom.json", state);
        asset("models/item/shelf_mushroom", """
                {"parent":"minecraft-redux:block/shelf_mushroom_stage0"}
                """);
    }

    private static JsonObject shelfElement(int[] from, int[] to, String texture, double[][] uvs) {
        JsonObject element = new JsonObject();
        element.add("from", intArray(from));
        element.add("to", intArray(to));
        JsonObject faces = new JsonObject();
        String[] directions = {"north", "east", "south", "west", "up", "down"};
        for (int index = 0; index < directions.length; index++) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", "#" + texture);
            face.add("uv", doubleArray(uvs[index]));
            if (directions[index].equals("south")) face.addProperty("cullface", "south");
            faces.add(directions[index], face);
        }
        element.add("faces", faces);
        return element;
    }

    private static JsonArray intArray(int[] values) {
        JsonArray array = new JsonArray();
        for (int value : values) array.add(value);
        return array;
    }

    private static JsonArray doubleArray(double[] values) {
        JsonArray array = new JsonArray();
        for (double value : values) array.add(value);
        return array;
    }

    private void hangingMoss() {
        asset("blockstates/pale_hanging_moss", """
                {"variants":{"tip=false":{"model":"minecraft-redux:block/pale_hanging_moss"},
                "tip=true":{"model":"minecraft-redux:block/pale_hanging_moss_tip"}}}
                """);
        for (String name : List.of("pale_hanging_moss", "pale_hanging_moss_tip")) {
            asset("models/block/" + name, """
                    {"parent":"minecraft:block/cross","textures":{"cross":"minecraft-redux:block/%s"}}
                    """.formatted(name));
        }
        asset("models/item/pale_hanging_moss", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft-redux:block/pale_hanging_moss"}}
                """);
    }

    private void emissiveCross(String name, String baseTexture, String emissiveTexture) throws IOException {
        var model = resource("/assets/minecraft/models/block/cross.json");
        var elements = model.getAsJsonArray("elements");
        var overlays = new JsonArray();
        elements.forEach(element -> {
            var copy = element.deepCopy().getAsJsonObject();
            offsetOverlayPlane(copy);
            for (var face : copy.getAsJsonObject("faces").entrySet()) {
                face.getValue().getAsJsonObject().addProperty("texture", "#emissive");
            }
            overlays.add(copy);
        });
        elements.addAll(overlays);
        model.add("textures", json("""
                {"particle":"#cross","cross":"%s","emissive":"%s"}
                """.formatted(baseTexture, emissiveTexture)));
        save("assets/minecraft-redux/models/block/" + name + ".json", model);
    }

    private static void offsetOverlayPlane(JsonObject element) {
        var from = element.getAsJsonArray("from");
        var to = element.getAsJsonArray("to");
        if (from.get(2).getAsFloat() == to.get(2).getAsFloat()) {
            from.set(2, new JsonPrimitive(from.get(2).getAsFloat() + 0.01F));
            to.set(2, new JsonPrimitive(to.get(2).getAsFloat() + 0.01F));
        } else if (from.get(0).getAsFloat() == to.get(0).getAsFloat()) {
            from.set(0, new JsonPrimitive(from.get(0).getAsFloat() + 0.01F));
            to.set(0, new JsonPrimitive(to.get(0).getAsFloat() + 0.01F));
        }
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
                {"textures":{"particle":"minecraft-redux:block/resin_clump","resin":"minecraft-redux:block/resin_clump"},
                "elements":[{"from":[3,4,0],"to":[12,12,0.7],"faces":{"south":{"texture":"#resin"}}},
                {"from":[6,2,0],"to":[10,9,1.1],"faces":{"south":{"texture":"#resin"}}},
                {"from":[2,8,0],"to":[6,13,1.45],"faces":{"south":{"texture":"#resin"}}}]}
                """);
        asset("models/item/resin_clump", """
                {"parent":"minecraft:item/generated","textures":{"layer0":"minecraft-redux:item/resin_clump"}}
                """);
    }

    private void creakingHeart() {
        var variants = new JsonObject();
        for (HeartState heartState : HeartState.values()) {
            String suffix = switch (heartState) {
                case DISABLED -> "";
                case DORMANT -> "_dormant";
                case AWAKE -> "_awake";
            };
            String name = "creaking_heart" + (heartState == HeartState.AWAKE ? "_active" : suffix);
            asset("models/block/" + name, """
                    {"parent":"minecraft:block/cube_column","textures":{"end":"minecraft-redux:block/creaking_heart_top%s",
                    "side":"minecraft-redux:block/%s"}}
                    """.formatted(suffix, "creaking_heart" + suffix));
            for (String axis : List.of("x", "y", "z")) {
                var variant = new JsonObject();
                variant.addProperty("model", "minecraft-redux:block/" + name);
                if (!axis.equals("y")) variant.addProperty("x", 90);
                if (axis.equals("x")) variant.addProperty("y", 90);
                variants.add("axis=" + axis + ",state=" + heartState.getSerializedName(), variant);
            }
        }
        var state = new JsonObject();
        state.add("variants", variants);
        save("assets/minecraft-redux/blockstates/creaking_heart.json", state);
        asset("models/block/creaking_heart_item", """
                {"parent":"minecraft-redux:block/creaking_heart"}
                """);
        asset("models/item/creaking_heart", """
                {"parent":"minecraft-redux:block/creaking_heart_item"}
                """);
    }

    private void strawBed() {
        var variants = new JsonObject();
        for (String part : List.of("head", "foot")) {
            addHorizontalVariants(variants, "part=" + part, "straw_bed_" + part, 180);
            asset("models/block/straw_bed_" + part,
                    strawBedModel(part.equals("head") ? strawBedHead(0) : strawBedFoot(0)));
        }
        var state = new JsonObject();
        state.add("variants", variants);
        save("assets/minecraft-redux/blockstates/straw_bed.json", state);
        var item = json(strawBedModel(strawBedFoot(-8) + "," + strawBedHead(8)));
        item.add("display", json("""
                {"gui":{"rotation":[30,225,0],"translation":[0,3,0],"scale":[0.42,0.42,0.42]}}
                """));
        save("assets/minecraft-redux/models/item/straw_bed.json", item);
    }

    private static void addHorizontalVariants(JsonObject variants, String condition, String model, int rotation) {
        for (String facing : List.of("north", "east", "south", "west")) {
            var variant = new JsonObject();
            variant.addProperty("model", "minecraft-redux:block/" + model);
            if (rotation != 0) variant.addProperty("y", rotation);
            variants.add("facing=" + facing + "," + condition, variant);
            rotation = (rotation + 90) % 360;
        }
    }

    private static String strawBedModel(String elements) {
        return """
                {"parent":"minecraft:block/block",
                "textures":{"particle":"minecraft-redux:block/straw_bed_particle","surface":"minecraft-redux:block/straw_bed"},
                "elements":[%s]}
                """.formatted(elements);
    }

    private static String strawBedHead(int z) {
        return """
                {"from":[0,0,%d],"to":[16,4,%d],"faces":{
                "up":{"texture":"#surface","uv":[6,5.25,2,3.25]},
                "down":{"texture":"#surface","uv":[10,3.25,6,5.25],"cullface":"down"},
                "east":{"texture":"#surface","uv":[0,5.25,2,6.25]},
                "west":{"texture":"#surface","uv":[6,5.25,8,6.25]}}},
                {"from":[0,0,%d],"to":[16,5,%d],"faces":{
                "up":{"texture":"#surface","uv":[6,2,2,0]},
                "down":{"texture":"#surface","uv":[10,0,6,2],"cullface":"down"},
                "north":{"texture":"#surface","uv":[2,2,6,3.25]},
                "south":{"texture":"#surface","uv":[8,2,12,3.25]},
                "east":{"texture":"#surface","uv":[0,2,2,3.25]},
                "west":{"texture":"#surface","uv":[6,2,8,3.25]}}}
                """.formatted(z, z + 8, z + 8, z + 16);
    }

    private static String strawBedFoot(int z) {
        return """
                {"from":[0,0,%d],"to":[16,4,%d],"faces":{
                "up":{"texture":"#surface","uv":[8,10.25,4,6.25]},
                "down":{"texture":"#surface","uv":[12,6.25,8,10.25],"cullface":"down"},
                "north":{"texture":"#surface","uv":[4,10.25,8,11.25]},
                "east":{"texture":"#surface","uv":[0,10.25,4,11.25]},
                "west":{"texture":"#surface","uv":[8,10.25,12,11.25]}}},
                {"from":[0,0.125,%d],"to":[16,0.125,%d],"faces":{
                "up":{"texture":"#surface","uv":[0,11.25,4,12],"rotation":180,"cullface":"north"},
                "down":{"texture":"#surface","uv":[0,12.75,4,12],"rotation":180,"cullface":"north"}}}
                """.formatted(z, z + 16, z - 3, z);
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
