package com.haugen.redux.datagen;

import com.google.gson.JsonObject;
import com.haugen.redux.content.food.FoodCatalog;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

/** Emits 1.21.1 recipes, models, tags, and complete regional fishing tables. */
final class ReduxFoodProvider implements DataProvider {
    private final FabricDataOutput output;
    ReduxFoodProvider(FabricDataOutput output) { this.output = output; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        var writes = new ArrayList<CompletableFuture<?>>();
        var catalog = FoodCatalog.DATA;
        for (var entry : catalog.getAsJsonObject("resources").entrySet()) {
            writes.add(DataProvider.saveStable(cache, entry.getValue(), output.getOutputFolder().resolve(entry.getKey())));
        }
        for (var definition : FoodCatalog.recipes()) {
                String name = definition.id().getPath();
                String item = definition.unlock();
                writes.add(DataProvider.saveStable(cache, definition.data(), output.getOutputFolder()
                        .resolve("data/" + definition.id().getNamespace() + "/recipe/" + name + ".json")));
                JsonObject advancement = new JsonObject();
                advancement.addProperty("parent", "minecraft:recipes/root");
                JsonObject criteria = new JsonObject();
                JsonObject criterion = new JsonObject();
                criterion.addProperty("trigger", "minecraft:inventory_changed");
                JsonObject conditions = new JsonObject();
                var items = new com.google.gson.JsonArray();
                JsonObject predicate = new JsonObject(); predicate.addProperty("items", item); items.add(predicate);
                conditions.add("items", items); criterion.add("conditions", conditions); criteria.add("has_ingredient", criterion);
                advancement.add("criteria", criteria);
                JsonObject rewards = new JsonObject();
                var recipes = new com.google.gson.JsonArray(); recipes.add(definition.id().toString());
                rewards.add("recipes", recipes); advancement.add("rewards", rewards);
                writes.add(DataProvider.saveStable(cache, advancement, output.getOutputFolder().resolve("data/minecraft-redux/advancement/recipes/" + name + ".json")));
        }
        for (var region : FoodCatalog.regions()) {
            writes.add(DataProvider.saveStable(cache, fishingTable(region), output.getOutputFolder().resolve(
                    "data/" + region.id().getNamespace() + "/loot_table/" + region.id().getPath() + ".json")));
        }
        JsonObject language = new JsonObject();
        for (var element : catalog.getAsJsonArray("foods")) {
            var food = element.getAsJsonObject();
            String id = food.get("id").getAsString();
            if (!id.startsWith("minecraft-redux:")) continue;
            String name = id.substring(id.indexOf(':') + 1);
            if (FoodCatalog.assets(food) == FoodCatalog.AssetOwnership.AUTHORED) continue;
            language.addProperty("item.minecraft-redux." + name, food.get("name").getAsString());
            JsonObject model = new JsonObject();
            model.addProperty("parent", "minecraft:item/generated");
            JsonObject textures = new JsonObject();
            textures.addProperty("layer0", food.get("texture").getAsString());
            model.add("textures", textures);
            writes.add(DataProvider.saveStable(cache, model, output.getOutputFolder().resolve("assets/minecraft-redux/models/item/" + name + ".json")));
        }
        language.addProperty("hud.minecraft-redux.hunger", "Healing blocked: %ss");
        language.addProperty("item.minecraft-redux.anglers_almanac", "Angler's Almanac");
        for (int stars = 1; stars <= 4; stars++) language.addProperty("subtitles.minecraft-redux.fishing." + stars + "_star", stars + " star catch");
        JsonObject bookModel = new JsonObject();
        bookModel.addProperty("parent", "minecraft:item/generated");
        JsonObject bookTextures = new JsonObject();
        bookTextures.addProperty("layer0", "minecraft:item/book");
        bookModel.add("textures", bookTextures);
        writes.add(DataProvider.saveStable(cache, bookModel, output.getOutputFolder().resolve("assets/minecraft-redux/models/item/anglers_almanac.json")));
        writes.add(DataProvider.saveStable(cache, language, output.getOutputFolder().resolve("assets/minecraft-redux/lang/en_us.json")));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    static JsonObject fishingTable(FoodCatalog.Region region) {
        var entries = new com.google.gson.JsonArray();
        for (var catchDefinition : region.catches()) {
            var entry = new JsonObject();
            entry.addProperty("type", catchDefinition.table().isPresent() ? "minecraft:loot_table" : "minecraft:item");
            entry.addProperty(catchDefinition.table().isPresent() ? "value" : "name",
                    catchDefinition.table().orElse(catchDefinition.item()).toString());
            entry.addProperty("weight", catchDefinition.weight());
            catchDefinition.biome().ifPresent(biome -> {
                var predicate = new JsonObject(); predicate.addProperty("biomes", biome.toString());
                var condition = new JsonObject(); condition.addProperty("condition", "minecraft:location_check");
                condition.add("predicate", predicate);
                var conditions = new com.google.gson.JsonArray(); conditions.add(condition);
                entry.add("conditions", conditions);
            });
            entries.add(entry);
        }
        var pool = new JsonObject();
        pool.addProperty("rolls", 1);
        pool.addProperty("bonus_rolls", 0);
        pool.add("entries", entries);
        var pools = new com.google.gson.JsonArray(); pools.add(pool);
        var table = new JsonObject();
        table.addProperty("type", "minecraft:fishing");
        table.add("pools", pools);
        table.addProperty("random_sequence", region.randomSequence().toString());
        return table;
    }
    @Override public String getName() { return "Minecraft Redux food and fishing"; }
}
