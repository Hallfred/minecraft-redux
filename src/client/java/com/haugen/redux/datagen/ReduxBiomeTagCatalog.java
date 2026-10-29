package com.haugen.redux.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tag inheritance and ecological groups for every authored biome, including data-only biomes. */
final class ReduxBiomeTagCatalog {
    record Entry(ResourceLocation vanillaSource, List<String> tags) {}

    static Map<ResourceLocation, Entry> load() {
        try (var input = ReduxBiomeTagCatalog.class.getResourceAsStream("/redux/biome-tags.json")) {
            if (input == null) throw new IllegalStateException("Missing biome tag catalog");
            var json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<ResourceLocation, Entry> entries = new LinkedHashMap<>();
            json.entrySet().forEach(entry -> {
                var value = entry.getValue().getAsJsonObject();
                entries.put(ResourceLocation.fromNamespaceAndPath("minecraft-redux", entry.getKey()),
                        new Entry(ResourceLocation.parse(value.get("vanilla_source").getAsString()),
                                value.getAsJsonArray("tags").asList().stream().map(JsonElement::getAsString).toList()));
            });
            return entries;
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    private ReduxBiomeTagCatalog() {}
}
