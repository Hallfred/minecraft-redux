package com.haugen.redux.datagen;

import com.haugen.redux.content.biome.BiomeCatalog;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.FeatureSorter;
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
                        if (relative.startsWith("models/block/glow_lichen"))
                            net.minecraft.client.renderer.block.model.BlockModel.fromString(model.toString());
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
        var dimension = ResourceLocation.withDefaultNamespace("worldgen/world_preset/normal.json");
        try (var reader = resources.getResourceOrThrow(dimension).openAsReader()) {
            var json = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("dimensions").getAsJsonObject("minecraft:overworld").getAsJsonObject("generator").getAsJsonObject("biome_source");
            var source = (net.minecraft.world.level.biome.MultiNoiseBiomeSource) net.minecraft.world.level.biome.BiomeSource.CODEC
                    .parse(registries.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
            FeatureSorter.buildFeaturesPerStep(source.possibleBiomes().stream().toList(), biome -> biome.value().getGenerationSettings().features(), true);
            var reached = new java.util.HashSet<ResourceLocation>();
            var themes = ReduxBiomes.keys().stream().map(net.minecraft.resources.ResourceKey::location).collect(java.util.stream.Collectors.toSet());
            for (var element : json.getAsJsonArray("biomes")) {
                var cell = element.getAsJsonObject();
                var id = ResourceLocation.parse(cell.get("biome").getAsString());
                if (!themes.contains(id) || reached.contains(id)) continue;
                var parameters = cell.getAsJsonObject("parameters");
                // Check interior climate points: merely listing a biome can leave it shadowed by another cell.
                search: for (float t : new float[]{0.5F, 0.2F, 0.8F}) for (float h : new float[]{0.5F, 0.2F, 0.8F})
                    for (float c : new float[]{0.5F, 0.2F, 0.8F}) for (float e : new float[]{0.5F, 0.2F, 0.8F}) for (float w : new float[]{0.5F, 0.2F, 0.8F}) {
                        var point = net.minecraft.world.level.biome.Climate.target(
                                climateValue(parameters, "temperature", t), climateValue(parameters, "humidity", h),
                                climateValue(parameters, "continentalness", c), climateValue(parameters, "erosion", e),
                                climateValue(parameters, "depth", 0.5F), climateValue(parameters, "weirdness", w));
                        if (source.getNoiseBiome(point).is(net.minecraft.resources.ResourceKey.create(Registries.BIOME, id))) {
                            reached.add(id);
                            break search;
                        }
                    }
            }
            if (!reached.containsAll(themes)) {
                themes.removeAll(reached);
                throw new IllegalStateException("Unreachable original biomes in the normal world preset: " + themes);
            }
            MinecraftRedux.LOGGER.info("Validated tag coverage for {} authored biomes, explicit climate placement for all landscape themes, and feature ordering across {} dimension biomes",
                    loaded.size(), source.possibleBiomes().size());
        } catch (IOException exception) { throw new UncheckedIOException(exception); }
    }

    private static float climateValue(JsonObject parameters, String name, float fraction) {
        var value = parameters.get(name);
        if (!value.isJsonArray()) return value.getAsFloat();
        var range = value.getAsJsonArray();
        return range.get(0).getAsFloat() + (range.get(1).getAsFloat() - range.get(0).getAsFloat()) * fraction;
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
