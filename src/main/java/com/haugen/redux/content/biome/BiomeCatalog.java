package com.haugen.redux.content.biome;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.haugen.redux.MinecraftRedux;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared tag inheritance and ecological membership for themes and data-only biomes. */
public final class BiomeCatalog {
    public record Entry(ResourceLocation vanillaSource, List<String> tags) {
        public Entry { tags = List.copyOf(tags); }
    }
    private static final Map<ResourceLocation, Entry> ENTRIES = load();

    public static Map<ResourceLocation, Entry> entries() { return ENTRIES; }

    private static Map<ResourceLocation, Entry> load() {
        try (var input = BiomeCatalog.class.getResourceAsStream("/redux/biome-tags.json")) {
            if (input == null) throw new IllegalStateException("Missing biome tag catalog");
            var json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<ResourceLocation, Entry> entries = new LinkedHashMap<>();
            json.entrySet().forEach(entry -> {
                var value = entry.getValue().getAsJsonObject();
                entries.put(MinecraftRedux.id(entry.getKey()), new Entry(ResourceLocation.parse(value.get("vanilla_source").getAsString()),
                        value.getAsJsonArray("tags").asList().stream().map(JsonElement::getAsString).toList()));
            });
            return Collections.unmodifiableMap(entries);
        } catch (java.io.IOException exception) { throw new java.io.UncheckedIOException(exception); }
    }

    private BiomeCatalog() {}
}
