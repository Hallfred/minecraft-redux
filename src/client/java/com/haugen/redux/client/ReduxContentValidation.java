package com.haugen.redux.client;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.FeatureSorter;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class ReduxContentValidation {
    static void verifyAssets(Path generated) {
        var roots = java.util.List.of(generated, generated.resolveSibling("resources"));
        int checked = 0;
        try {
            for (var root : roots) {
                Path assets = root.resolve("assets/minecraft-redux");
                if (!Files.exists(assets)) continue;
                try (var files = Files.walk(assets)) {
                    for (var file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                        String relative = assets.relativize(file).toString().replace('\\', '/');
                        if (!relative.startsWith("models/")) continue;
                        JsonObject model;
                        try (var reader = Files.newBufferedReader(file)) { model = JsonParser.parseReader(reader).getAsJsonObject(); }
                        if (model.has("parent")) requireAsset(roots, "models/", model.get("parent").getAsString(), ".json", file);
                        if (model.has("textures")) for (var entry : model.getAsJsonObject("textures").entrySet()) {
                            requireAsset(roots, "textures/", entry.getValue().getAsString(), ".png", file);
                        }
                        checked++;
                    }
                }
            }
        } catch (IOException exception) { throw new UncheckedIOException(exception); }
        MinecraftRedux.LOGGER.info("Validated parent models and texture references for {} Redux models", checked);
    }

    private static void requireAsset(java.util.List<Path> roots, String folder, String id, String extension, Path source) {
        if (id.startsWith("#") || id.contains("builtin/")) return;
        if (!id.contains(":")) id = "minecraft:" + id;
        String path = "assets/" + id.replace(":", "/" + folder) + extension;
        if (roots.stream().anyMatch(root -> Files.isRegularFile(root.resolve(path)))) return;
        try (var resource = ReduxContentValidation.class.getResourceAsStream("/" + path)) {
            if (resource == null) throw new IllegalStateException("Missing asset " + id + " referenced by " + source);
        } catch (IOException exception) { throw new UncheckedIOException(exception); }
    }

    static void verify(RegistryAccess registries) {
        var climate = registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .get(ResourceLocation.withDefaultNamespace("overworld")).parameters();
        for (var entry : ReduxBiomes.BiomesHashMap.entrySet()) {
            if (climate.values().stream().noneMatch(cell -> cell.getSecond().is(entry.getValue()))) {
                throw new IllegalStateException("No natural Overworld climate entries for " + entry.getKey());
            }
        }
        var biomes = climate.values().stream().map(com.mojang.datafixers.util.Pair::getSecond).distinct().toList();
        FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true);
        MinecraftRedux.LOGGER.info("Validated natural placement for all {} Redux biomes and feature ordering across {} Overworld biomes",
                ReduxBiomes.BiomesHashMap.size(), biomes.size());
    }
}
