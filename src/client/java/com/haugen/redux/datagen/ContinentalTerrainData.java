package com.haugen.redux.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.List;

/** Clones the existing density graph under new keys, so old saved generators keep their terrain. */
final class ContinentalTerrainData {
    private final FabricDataOutput output;
    private final CachedOutput cache;
    private final List<CompletableFuture<?>> saves;
    private final Map<String, String> copies;
    private final Map<String, JsonElement> overrides;

    private ContinentalTerrainData(FabricDataOutput output, CachedOutput cache, List<CompletableFuture<?>> saves,
                                   Map<String, JsonElement> overrides, Map<String, String> copies) {
        this.output = output; this.cache = cache; this.saves = saves; this.overrides = overrides;
        this.copies = copies;
    }

    static void generate(FabricDataOutput output, CachedOutput cache, List<CompletableFuture<?>> saves,
                         String preset, JsonObject legacySettings, Map<String, JsonElement> overrides,
                         Map<String, String> copies) throws IOException {
        var generator = new ContinentalTerrainData(output, cache, saves, overrides, copies);
        var settings = legacySettings.deepCopy();
        var router = generator.rewrite(settings.get("noise_router")).getAsJsonObject();
        // Direct temperature marker is also the activation/version/configuration boundary.
        router.add("temperature", field("temperature"));
        router.add("vegetation", field("humidity"));
        var river = new JsonObject();
        river.addProperty("type", "minecraft:min");
        river.add("argument1", router.get("final_density"));
        river.add("argument2", field("river_cut"));
        router.add("final_density", river);
        router.add("fluid_level_floodedness", riverAquifer(1, router.get("fluid_level_floodedness")));
        router.add("barrier", riverAquifer(-1, router.get("barrier")));
        settings.add("noise_router", router);
        // Inland, mild, moderately humid, eroded terrain: vanilla still chooses the safe surface position.
        settings.add("spawn_target", JsonParser.parseString("""
                [{"temperature":[-0.15,0.2],"humidity":[-0.25,0.5],"continentalness":[0.1,0.7],
                  "erosion":[0.0,0.7],"depth":0.0,"weirdness":[-0.5,0.5],"offset":0.0}]
                """));
        generator.save("noise_settings/continents_" + preset, settings);
    }

    private JsonElement rewrite(JsonElement element) throws IOException {
        if (element.isJsonArray()) {
            var result = new com.google.gson.JsonArray();
            for (var child : element.getAsJsonArray()) result.add(rewrite(child));
            return result;
        }
        if (element.isJsonObject()) {
            var result = new JsonObject();
            for (var entry : element.getAsJsonObject().entrySet()) {
                // Noise and codec identifiers aren't density references, even when registry names overlap.
                result.add(entry.getKey(), entry.getKey().equals("noise") || entry.getKey().equals("type")
                        ? entry.getValue().deepCopy() : rewrite(entry.getValue()));
            }
            return result;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) return element.deepCopy();
        String reference = element.getAsString();
        if (!reference.contains(":")) return element.deepCopy();
        String path = reference.substring(reference.indexOf(':') + 1);
        if (reference.startsWith("minecraft:overworld")) {
            String name = path.substring(path.lastIndexOf('/') + 1);
            String field = switch (name) {
                case "continents" -> "continents";
                case "temperature" -> "temperature";
                case "vegetation" -> "humidity";
                case "erosion", "base_erosion" -> "erosion";
                case "ridges" -> "ridges";
                default -> null;
            };
            if (field != null) return field(field);
        }
        if (copies.containsKey(reference)) return new JsonPrimitive(copies.get(reference));
        var source = overrides.get(reference);
        if (source == null) {
            String resource = "data/" + reference.substring(0, reference.indexOf(':'))
                    + "/worldgen/density_function/" + path + ".json";
            try (var stream = ContinentalTerrainData.class.getClassLoader().getResourceAsStream(resource)) {
                if (stream == null) return element.deepCopy();
                source = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            }
        }
        String target = "continental/" + reference.replace(':', '/');
        String id = "minecraft-redux:" + target;
        copies.put(reference, id);
        save("density_function/" + target, rewrite(source));
        return new JsonPrimitive(id);
    }

    private void save(String path, JsonElement value) {
        saves.add(DataProvider.saveStable(cache, value,
                output.getOutputFolder().resolve("data/minecraft-redux/worldgen/" + path + ".json")));
    }
    private static JsonObject field(String name) {
        var result = new JsonObject();
        result.addProperty("type", "minecraft-redux:continental");
        result.addProperty("field", name);
        return result;
    }
    private static JsonObject riverAquifer(int value, JsonElement original) {
        var result = new JsonObject();
        result.addProperty("type", "minecraft:range_choice");
        result.add("input", field("river_wet"));
        result.addProperty("min_inclusive", 0.5);
        result.addProperty("max_exclusive", 1.5);
        result.addProperty("when_in_range", value);
        result.add("when_out_of_range", original);
        return result;
    }
}
