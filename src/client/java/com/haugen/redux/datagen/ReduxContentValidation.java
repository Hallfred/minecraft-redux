package com.haugen.redux.datagen;

import com.haugen.redux.content.biome.BiomeCatalog;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.core.registries.BuiltInRegistries;
import com.haugen.redux.content.food.FoodCatalog;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class ReduxContentValidation {
    static void verifyAssets(Path generated, Path authored) {
        var roots = java.util.List.of(generated, authored);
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
                        BlockModel.fromString(model.toString());
                        if (model.has("parent")) requireAsset(roots, "models/", model.get("parent").getAsString(), ".json", file);
                        if (model.has("textures")) for (var entry : model.getAsJsonObject("textures").entrySet()) {
                            requireAsset(roots, "textures/", entry.getValue().getAsString(), ".png", file);
                        }
                        verifyFaceTextures(roots, model, file);
                        checked++;
                    }
                }
            }
        } catch (IOException exception) { throw new UncheckedIOException(exception); }
        MinecraftRedux.LOGGER.info("Validated parent models and texture references for {} Redux models", checked);
    }

    private static void verifyFaceTextures(java.util.List<Path> roots, JsonObject model, Path file) {
        if (!model.has("elements")) return;
        for (var element : model.getAsJsonArray("elements")) {
            for (var face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                String texture = face.getValue().getAsJsonObject().get("texture").getAsString();
                if (texture.startsWith("#") && !model.has("parent")) {
                    var textures = model.getAsJsonObject("textures");
                    var visited = new java.util.HashSet<String>();
                    while (texture.startsWith("#")) {
                        String key = texture.substring(1);
                        if (textures == null || !textures.has(key) || !visited.add(key)) {
                            throw new IllegalStateException("Unresolved face texture " + texture + " in " + file);
                        }
                        texture = textures.get(key).getAsString();
                    }
                }
                requireAsset(roots, "textures/", texture, ".png", file);
            }
        }
    }

    private static void requireAsset(java.util.List<Path> roots, String folder, String id, String extension, Path source) {
        if (id.startsWith("#") || id.contains("builtin/")) return;
        var asset = ResourceLocation.parse(id).withPath(path -> folder + path + extension);
        String path = "assets/" + asset.getNamespace() + "/" + asset.getPath();
        for (Path root : roots) {
            if (Files.isRegularFile(root.resolve(path))) return;
        }
        // Processed resources on the classpath can contain yesterday's generated files.
        if (Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, asset) == null)
            throw new IllegalStateException("Missing asset " + id + " referenced by " + source);
    }

    static void verify(ResourceManager resources, RegistryAccess registries) {
        verifyFoodAndRecipes(resources, registries);
        var climate = registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .get(ResourceLocation.withDefaultNamespace("overworld")).parameters();
        for (var definition : ReduxBiomes.definitions()) {
            if (climate.values().stream().noneMatch(cell -> cell.getSecond().is(definition.key()))) {
                throw new IllegalStateException("No natural Overworld climate entries for " + definition.name());
            }
        }
        var biomes = climate.values().stream().map(com.mojang.datafixers.util.Pair::getSecond).distinct().toList();
        FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true);
        MinecraftRedux.LOGGER.info("Validated natural placement for all {} Redux biomes and feature ordering across {} Overworld biomes",
                ReduxBiomes.definitions().size(), biomes.size());
        verifyAuthoredOverworld(resources, registries);
    }

    private static void verifyAuthoredOverworld(ResourceManager resources, RegistryAccess registries) {
        var catalog = BiomeCatalog.entries();
        var registry = registries.registryOrThrow(Registries.BIOME);
        var loaded = registry.keySet().stream().filter(id -> id.getNamespace().equals(MinecraftRedux.MOD_ID))
                .collect(java.util.stream.Collectors.toSet());
        loaded.removeAll(com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy.INSTANCE.biomes().keySet());
        if (!loaded.equals(catalog.keySet())) throw new IllegalStateException("Biome tag catalog must cover exactly the authored biomes");
        catalog.forEach((id, entry) -> {
            if (!registry.containsKey(entry.vanillaSource())) throw new IllegalStateException("Unknown tag-inheritance biome " + entry.vanillaSource());
            var tags = new java.util.ArrayList<>(entry.tags());
            tags.add("minecraft:is_overworld");
            for (String tag : tags) {
                var location = ResourceLocation.parse(tag);
                var path = ResourceLocation.fromNamespaceAndPath(location.getNamespace(), "tags/worldgen/biome/" + location.getPath() + ".json");
                try (var reader = resources.getResourceOrThrow(path).openAsReader()) {
                    var values = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values");
                    if (!values.contains(new com.google.gson.JsonPrimitive(id.toString())))
                        throw new IllegalStateException("Biome " + id + " is missing from tag " + tag);
                } catch (IOException exception) { throw new UncheckedIOException(exception); }
            }
        });
        var source = (MultiNoiseBiomeSource) registries.registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld().getBiomeSource();
        FeatureSorter.buildFeaturesPerStep(source.possibleBiomes().stream().toList(), biome -> biome.value().getGenerationSettings().features(), true);
        var missing = new java.util.HashSet<>(ReduxBiomes.keys());
        var palette = ((com.haugen.redux.mixin.MultiNoiseBiomeSourceAccessor) source).redux$parameters();
        for (var cell : palette.values()) {
            var biome = cell.getSecond().unwrapKey().orElseThrow();
            if (!missing.contains(biome)) continue;
            var parameters = cell.getFirst();
            // A biome listed in the palette can still be shadowed by other climate cells.
            float[] fractions = {0.5F, 0.2F, 0.8F};
            search: for (float t : fractions) for (float h : fractions) for (float c : fractions)
                for (float e : fractions) for (float w : fractions) {
                    var point = new Climate.TargetPoint(climateValue(parameters.temperature(), t),
                            climateValue(parameters.humidity(), h), climateValue(parameters.continentalness(), c),
                            climateValue(parameters.erosion(), e), climateValue(parameters.depth(), 0.5F),
                            climateValue(parameters.weirdness(), w));
                    if (source.getNoiseBiome(point).is(biome)) {
                        missing.remove(biome);
                        break search;
                    }
                }
        }
        if (!missing.isEmpty()) throw new IllegalStateException("Unreachable original biomes in the normal world preset: " + missing);
        MinecraftRedux.LOGGER.info("Validated tag coverage for {} authored biomes, explicit climate placement for all landscape themes, and feature ordering across {} dimension biomes",
                loaded.size(), source.possibleBiomes().size());
    }

    private static long climateValue(Climate.Parameter parameter, float fraction) {
        return parameter.min() + Math.round((parameter.max() - parameter.min()) * fraction);
    }

    private static void verifyFoodAndRecipes(ResourceManager resources, RegistryAccess registries) {
        for (var element : FoodCatalog.DATA.getAsJsonArray("fishes")) {
            var id = ResourceLocation.parse(element.getAsJsonObject().get("id").getAsString());
            if (!BuiltInRegistries.ITEM.containsKey(id)) {
                throw new IllegalStateException("Unregistered fishing catch: " + id);
            }
        }
        var recipes = resources.listResources("recipe", id -> id.getNamespace().equals(MinecraftRedux.MOD_ID)
                && id.getPath().endsWith(".json"));
        for (var entry : recipes.entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                var result = Recipe.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseReader(reader));
                result.getOrThrow(message -> new IllegalStateException("Invalid recipe " + entry.getKey() + ": " + message));
            } catch (IOException exception) { throw new UncheckedIOException(exception); }
        }
        MinecraftRedux.LOGGER.info("Validated registered fishing catches and {} Redux recipes", recipes.size());
    }
}
