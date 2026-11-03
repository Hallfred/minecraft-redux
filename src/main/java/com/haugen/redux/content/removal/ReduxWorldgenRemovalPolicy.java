package com.haugen.redux.content.removal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.state.BlockState;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Worldgen selection changes; registry entries stay present for saved worlds.
 */
public final class ReduxWorldgenRemovalPolicy {
    public static final ReduxWorldgenRemovalPolicy INSTANCE = load();
    private final Set<ResourceLocation> structures;
    private final Set<ResourceLocation> configuredFeatures;
    private final Set<ResourceLocation> placedFeatures;
    private final Map<ResourceLocation, ResourceLocation> biomes;
    private final Map<ResourceLocation, ResourceLocation> blocks;
    private final Map<ResourceLocation, ResourceLocation> structureTemplates;
    private volatile Map<BlockState, BlockState> generatedBlockReplacements;

    public ReduxWorldgenRemovalPolicy(JsonObject json) {
        for (String key : json.keySet()) {
            if (!Set.of("structures", "biomes", "configured_features", "placed_features", "block_replacements", "structure_template_replacements").contains(key))
                throw new IllegalArgumentException("Unknown worldgen-removal key: " + key);
        }
        structures = ids(json, "structures");
        configuredFeatures = ids(json, "configured_features");
        placedFeatures = ids(json, "placed_features");
        if (!json.has("biomes") || !json.get("biomes").isJsonObject())
            throw new IllegalArgumentException("biomes must map removed IDs to replacement IDs");
        Map<ResourceLocation, ResourceLocation> replacements = new LinkedHashMap<>();
        json.getAsJsonObject("biomes").entrySet().forEach(entry -> replacements.put(
                id(entry.getKey()), stringId(entry.getValue())));
        biomes = Collections.unmodifiableMap(replacements);
        for (ResourceLocation removed : biomes.keySet()) terminalReplacement(removed);
        Map<ResourceLocation, ResourceLocation> blockMap = new LinkedHashMap<>();
        if (json.has("block_replacements")) {
            if (!json.get("block_replacements").isJsonObject())
                throw new IllegalArgumentException("block_replacements must be an object");
            json.getAsJsonObject("block_replacements").entrySet().forEach(entry ->
                    blockMap.put(id(entry.getKey()), stringId(entry.getValue())));
        }
        blocks = Collections.unmodifiableMap(blockMap);
        Map<ResourceLocation, ResourceLocation> templateMap = new LinkedHashMap<>();
        if (json.has("structure_template_replacements")) {
            if (!json.get("structure_template_replacements").isJsonObject())
                throw new IllegalArgumentException("structure_template_replacements must be an object");
            json.getAsJsonObject("structure_template_replacements").entrySet().forEach(entry ->
                    templateMap.put(id(entry.getKey()), stringId(entry.getValue())));
        }
        structureTemplates = Collections.unmodifiableMap(templateMap);
    }

    private static ReduxWorldgenRemovalPolicy load() {
        try (InputStream stream = ReduxWorldgenRemovalPolicy.class.getResourceAsStream("/redux/worldgen-removal.json")) {
            if (stream == null) throw new IllegalStateException("Missing redux/worldgen-removal.json");
            return new ReduxWorldgenRemovalPolicy(JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid worldgen-removal.json: " + exception.getMessage(), exception);
        }
    }

    private static ResourceLocation id(String value) {
        if (!value.contains(":")) throw new IllegalArgumentException("Use a full namespaced ID: " + value);
        ResourceLocation id = ResourceLocation.parse(value);
        for (String segment : id.getPath().split("/")) {
            if (segment.equals(".") || segment.equals(".."))
                throw new IllegalArgumentException("Invalid relative ID: " + value);
        }
        return id;
    }

    private static ResourceLocation stringId(JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Worldgen IDs must be strings");
        return id(value.getAsString());
    }

    private static Set<ResourceLocation> ids(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonArray())
            throw new IllegalArgumentException(key + " must be an array");
        Set<ResourceLocation> result = new LinkedHashSet<>();
        json.getAsJsonArray(key).forEach(value -> result.add(stringId(value)));
        return Collections.unmodifiableSet(result);
    }

    private ResourceLocation terminalReplacement(ResourceLocation source) {
        Set<ResourceLocation> visited = new LinkedHashSet<>();
        ResourceLocation result = source;
        while (biomes.containsKey(result)) {
            if (!visited.add(result)) throw new IllegalArgumentException("Biome replacement cycle at " + result);
            result = biomes.get(result);
        }
        return result;
    }

    public Set<ResourceLocation> structures() {
        return structures;
    }

    public Map<ResourceLocation, ResourceLocation> structureTemplateReplacements() {
        return structureTemplates;
    }

    public Set<ResourceLocation> configuredFeatures() {
        return configuredFeatures;
    }

    public Set<ResourceLocation> placedFeatures() {
        return placedFeatures;
    }

    public Map<ResourceLocation, ResourceLocation> biomes() {
        return biomes;
    }

    public Map<ResourceLocation, ResourceLocation> blockReplacements() {
        return blocks;
    }

    /**
     * Replace removed blocks in generated structures and features, preserving compatible properties.
     */
    public BlockState replaceGeneratedBlock(BlockState state) {
        var replacements = generatedBlockReplacements;
        if (replacements == null) {
            synchronized (this) {
                replacements = generatedBlockReplacements;
                if (replacements == null) {
                    // Block states are canonical. Resolve only removed states once,
                    // after registration, before concurrent chunk generation uses them.
                    Map<BlockState, BlockState> resolved = new IdentityHashMap<>();
                    blocks.forEach((source, target) -> BuiltInRegistries.BLOCK.getOptional(source).ifPresent(block -> {
                        var replacement = BuiltInRegistries.BLOCK.getOptional(target).orElseThrow(() ->
                                new IllegalStateException("Unknown worldgen replacement block: " + target));
                        for (BlockState original : block.getStateDefinition().getPossibleStates()) {
                            resolved.put(original, replacement.withPropertiesOf(original));
                        }
                    }));
                    replacements = Collections.unmodifiableMap(resolved);
                    generatedBlockReplacements = replacements;
                }
            }
        }
        return replacements.getOrDefault(state, state);
    }

    /**
     * Rebuild once per biome source, retaining every original climate point.
     */
    public Climate.ParameterList<Holder<Biome>> replaceBiomes(Climate.ParameterList<Holder<Biome>> original) {
        Map<ResourceLocation, Holder<Biome>> available = new LinkedHashMap<>();
        boolean changed = false;
        for (var entry : original.values()) {
            var key = entry.getSecond().unwrapKey();
            if (key.isPresent()) {
                var id = key.get().location();
                available.putIfAbsent(id, entry.getSecond());
                changed |= biomes.containsKey(id);
            }
        }
        if (!changed) return original;
        var values = new ArrayList<Pair<Climate.ParameterPoint, Holder<Biome>>>();
        for (var entry : original.values()) {
            Holder<Biome> biome = entry.getSecond();
            var key = biome.unwrapKey();
            if (key.isPresent() && biomes.containsKey(key.get().location())) {
                ResourceLocation target = terminalReplacement(key.get().location());
                biome = available.get(target);
                if (biome == null) throw new IllegalStateException("Replacement biome " + target
                        + " is absent from this multi-noise source; update redux/worldgen-removal.json");
            }
            values.add(Pair.of(entry.getFirst(), biome));
        }
        return new Climate.ParameterList<>(values);
    }
}
