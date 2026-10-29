package com.haugen.redux.datagen;

import com.google.gson.JsonObject;
import com.haugen.redux.content.food.FoodCatalog;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;

/** Emits 1.21.1 recipes, models, tags, and complete regional fishing tables. */
final class ReduxFoodProvider implements DataProvider {
    private final FabricDataOutput output;
    ReduxFoodProvider(FabricDataOutput output) { this.output = output; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        var writes = new ArrayList<CompletableFuture<?>>();
        var catalog = FoodCatalog.DATA;
        for (var entry : catalog.getAsJsonObject("resources").entrySet()) {
            writes.add(DataProvider.saveStable(cache, entry.getValue(), output.getOutputFolder().resolve(entry.getKey())));
            String prefix = "data/minecraft-redux/recipe/";
            if (entry.getKey().startsWith(prefix)) {
                String name = entry.getKey().substring(prefix.length()).replaceFirst("\\.json$", "");
                var recipe = entry.getValue().getAsJsonObject();
                com.google.gson.JsonElement ingredient;
                if (recipe.has("ingredient")) ingredient = recipe.get("ingredient");
                else if (recipe.has("ingredients")) ingredient = recipe.getAsJsonArray("ingredients").get(0);
                else ingredient = recipe.getAsJsonObject("key").entrySet().iterator().next().getValue();
                while (ingredient.isJsonArray()) ingredient = ingredient.getAsJsonArray().get(0);
                var value = ingredient.getAsJsonObject();
                String item = value.has("item") ? value.get("item").getAsString() : "#" + value.get("tag").getAsString();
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
                var recipes = new com.google.gson.JsonArray(); recipes.add("minecraft-redux:" + name);
                rewards.add("recipes", recipes); advancement.add("rewards", rewards);
                writes.add(DataProvider.saveStable(cache, advancement, output.getOutputFolder().resolve("data/minecraft-redux/advancement/recipes/" + name + ".json")));
            }
        }
        JsonObject language = new JsonObject();
        for (var element : catalog.getAsJsonArray("foods")) {
            var food = element.getAsJsonObject();
            String id = food.get("id").getAsString();
            if (!id.startsWith("minecraft-redux:")) continue;
            String name = id.substring(id.indexOf(':') + 1);
            // Wildlife's existing models and translations keep their established identities.
            if (java.util.Set.of("bass", "catfish", "cooked_egg").contains(name)) continue;
            language.addProperty("item.minecraft-redux." + name, food.get("name").getAsString());
            JsonObject model = new JsonObject();
            model.addProperty("parent", "minecraft:item/generated");
            JsonObject textures = new JsonObject();
            textures.addProperty("layer0", food.get("texture").getAsString());
            model.add("textures", textures);
            writes.add(DataProvider.saveStable(cache, model, output.getOutputFolder().resolve("assets/minecraft-redux/models/item/" + name + ".json")));
        }
        language.addProperty("tooltip.minecraft-redux.healing", "Restores %s hearts");
        language.addProperty("tooltip.minecraft-redux.cleanse_all", "Clears all effects");
        language.addProperty("tooltip.minecraft-redux.cleanse_harmful", "Clears harmful effects");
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

    @Override public String getName() { return "Minecraft Redux food and fishing"; }
}
