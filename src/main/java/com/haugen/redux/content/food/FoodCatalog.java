package com.haugen.redux.content.food;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** Pinned, normalized Matcha source data; shared by registration and datagen. */
public final class FoodCatalog {
    public static final JsonObject DATA = load();
    private static final List<Fish> FISHES = DATA.getAsJsonArray("fishes").asList().stream().map(element -> {
        var json = element.getAsJsonObject();
        return new Fish(ResourceLocation.parse(json.get("id").getAsString()), json.get("rarity").getAsInt());
    }).toList();
    private static final List<Region> REGIONS = DATA.getAsJsonArray("regions").asList().stream().map(element -> {
        var json = element.getAsJsonObject();
        var catches = json.getAsJsonArray("catches").asList().stream().map(value -> {
            var entry = value.getAsJsonObject();
            return new Catch(ResourceLocation.parse(entry.get("item").getAsString()),
                    entry.has("table") ? Optional.of(ResourceLocation.parse(entry.get("table").getAsString())) : Optional.<ResourceLocation>empty(),
                    entry.get("weight").getAsInt(),
                    entry.has("biome") ? Optional.of(ResourceLocation.parse(entry.get("biome").getAsString())) : Optional.<ResourceLocation>empty());
        }).toList();
        return new Region(ResourceLocation.parse(json.get("id").getAsString()), json.get("title").getAsString(),
                ResourceLocation.parse(json.get("random_sequence").getAsString()), catches);
    }).toList();
    private static final List<RecipeDefinition> RECIPES = DATA.getAsJsonArray("recipes").asList().stream().map(element -> {
        var json = element.getAsJsonObject();
        return new RecipeDefinition(ResourceLocation.parse(json.get("id").getAsString()), json.get("unlock").getAsString(),
                json.getAsJsonObject("data"));
    }).toList();

    static {
        var ids = new HashSet<ResourceLocation>();
        for (var region : REGIONS) if (!ids.add(region.id())) throw new IllegalArgumentException("Duplicate fishing region: " + region.id());
        ids.clear();
        for (var recipe : RECIPES) if (!ids.add(recipe.id())) throw new IllegalArgumentException("Duplicate food recipe: " + recipe.id());
    }

    public static List<Fish> fishes() { return FISHES; }
    public static List<Region> regions() { return REGIONS; }
    public static List<RecipeDefinition> recipes() { return RECIPES; }
    public enum AssetOwnership { AUTHORED, GENERATED }
    public static AssetOwnership assets(JsonObject definition) {
        return AssetOwnership.valueOf(definition.get("assets").getAsString().toUpperCase(java.util.Locale.ROOT));
    }

    public record Fish(ResourceLocation item, int rarity) {
        public Fish {
            if (rarity < 1 || rarity > 4) throw new IllegalArgumentException("Invalid fish rarity: " + item);
        }
    }
    public record Catch(ResourceLocation item, Optional<ResourceLocation> table, int weight, Optional<ResourceLocation> biome) {
        public Catch {
            if (weight < 1) throw new IllegalArgumentException("Invalid catch weight: " + item);
        }
    }
    public record Region(ResourceLocation id, String title, ResourceLocation randomSequence, List<Catch> catches) {
        public Region {
            catches = List.copyOf(catches);
            if (catches.isEmpty()) throw new IllegalArgumentException("Empty fishing region: " + id);
        }
    }
    public record RecipeDefinition(ResourceLocation id, String unlock, JsonObject data) {
        public RecipeDefinition {
            ResourceLocation.parse(unlock.startsWith("#") ? unlock.substring(1) : unlock);
            data = data.deepCopy();
        }
        @Override public JsonObject data() { return data.deepCopy(); }
    }

    private static JsonObject load() {
        try (var stream = FoodCatalog.class.getResourceAsStream("/redux/matcha/food-and-fishing.json")) {
            if (stream == null) throw new IllegalStateException("Missing food and fishing catalog");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    private FoodCatalog() {}
}
