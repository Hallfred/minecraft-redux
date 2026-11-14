package com.haugen.redux;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import com.haugen.redux.registry.ReduxBiomes;

public class WorldPresetGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void noiseWorldsOrderFeaturesAfterFabricBiomeModifications(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.registryOrThrow(Registries.BIOME);
        // Datagen sees authored data, before Fabric appends features to these vanilla biomes.
        // Require the runtime modification so this regression cannot pass on unmodified lists.
        var goldenGrass = com.haugen.redux.worldgen.plant.ReduxPlantFeatures.GOLDEN_PLACED;
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.SUNFLOWER_PLAINS).value().getGenerationSettings()
                        .features().stream().flatMap(net.minecraft.core.HolderSet::stream).anyMatch(feature -> feature.is(goldenGrass)),
                "Regression must include Fabric's injected golden grass");
        var presets = registries.registryOrThrow(Registries.WORLD_PRESET);
        for (var key : java.util.List.of(WorldPresets.NORMAL, WorldPresets.LARGE_BIOMES, WorldPresets.AMPLIFIED)) {
            var generator = presets.getHolderOrThrow(key).value().createWorldDimensions().overworld();
            net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(
                    generator.getBiomeSource().possibleBiomes().stream().toList(),
                    biome -> generator.getBiomeGenerationSettings(biome).features(), true);
        }
        // Older saves can retain the vanilla parameter-list source rather than authored preset cells.
        var savedSource = net.minecraft.world.level.biome.BiomeSource.CODEC.parse(
                registries.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(
                        "{\"type\":\"minecraft:multi_noise\",\"preset\":\"minecraft:overworld\"}")).getOrThrow();
        var savedGenerator = new NoiseBasedChunkGenerator(savedSource, registries.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD));
        net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(savedSource.possibleBiomes().stream().toList(),
                biome -> savedGenerator.getBiomeGenerationSettings(biome).features(), true);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void selectedWorldTypesSurviveDatapackDimensionLoading(GameTestHelper helper) throws Exception {
        var registries = helper.getLevel().registryAccess();
        var resources = helper.getLevel().getServer().getResourceManager();
        var dimensions = new MappedRegistry<LevelStem>(Registries.LEVEL_STEM, Lifecycle.stable());
        // Load the actual dimension resources, just as world creation does before baking the selected preset.
        for (var entry : resources.listResources("dimension", id -> id.getPath().endsWith(".json")).entrySet()) {
            var location = entry.getKey();
            var id = ResourceLocation.fromNamespaceAndPath(location.getNamespace(),
                    location.getPath().substring("dimension/".length(), location.getPath().length() - 5));
            try (var reader = entry.getValue().openAsReader()) {
                var stem = LevelStem.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE),
                        JsonParser.parseReader(reader)).getOrThrow();
                dimensions.register(ResourceKey.create(Registries.LEVEL_STEM, id), stem, RegistrationInfo.BUILT_IN);
            }
        }
        var loaded = dimensions.freeze();
        var presets = registries.registryOrThrow(Registries.WORLD_PRESET);
        var flat = presets.getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
        var baked = flat.bake(loaded).dimensions().getOrThrow(LevelStem.OVERWORLD).generator();
        helper.assertTrue(baked instanceof FlatLevelSource,
                "Superflat was replaced during dimension loading by " + baked.getClass().getSimpleName());
        checkFlatLayers(helper, (FlatLevelSource) baked, 2, Blocks.DIRT, Blocks.GRASS_BLOCK);
        helper.assertTrue(baked.getBiomeSource().getNoiseBiome(0, 0, 0, helper.getLevel().getChunkSource().randomState().sampler())
                .is(Biomes.PLAINS), "Default Superflat must keep its Plains biome");

        var customSettings = FlatLevelGeneratorSettings.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString("""
                        {"biome":"minecraft:desert","structure_overrides":[],"layers":[
                          {"block":"minecraft:bedrock","height":1},
                          {"block":"minecraft:sandstone","height":7},
                          {"block":"minecraft:sand","height":1}]}
                        """)).getOrThrow();
        var customized = flat.replaceOverworldGenerator(registries, new FlatLevelSource(customSettings));
        var customGenerator = customized.bake(loaded).dimensions().getOrThrow(LevelStem.OVERWORLD).generator();
        helper.assertTrue(customGenerator instanceof FlatLevelSource, "Customized Superflat must also survive dimension loading");
        checkFlatLayers(helper, (FlatLevelSource) customGenerator, 7, Blocks.SANDSTONE, Blocks.SAND);
        helper.assertTrue(customGenerator.getBiomeSource().getNoiseBiome(0, 0, 0, helper.getLevel().getChunkSource().randomState().sampler())
                .is(Biomes.DESERT), "Customized Superflat must keep its selected biome");
        for (var key : java.util.List.of(WorldPresets.NORMAL, WorldPresets.LARGE_BIOMES, WorldPresets.AMPLIFIED,
                WorldPresets.SINGLE_BIOME_SURFACE, WorldPresets.DEBUG)) {
            var selected = presets.getHolderOrThrow(key).value().createWorldDimensions();
            helper.assertTrue(selected.bake(loaded).dimensions().getOrThrow(LevelStem.OVERWORLD).generator() == selected.overworld(),
                    "Datapack dimensions must preserve the selected generator for " + key.location());
        }
        helper.succeed();
    }

    private static void checkFlatLayers(GameTestHelper helper, FlatLevelSource generator, int middleHeight,
                                        net.minecraft.world.level.block.Block middle, net.minecraft.world.level.block.Block top) {
        var level = helper.getLevel();
        int bottom = level.getMinBuildHeight();
        for (var pos : java.util.List.of(new ChunkPos(0, 0), new ChunkPos(-1, 2), new ChunkPos(8, -3))) {
            var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
            generator.fillFromNoise(Blender.empty(), level.getChunkSource().randomState(), level.structureManager(), chunk).join();
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                helper.assertTrue(chunk.getBlockState(new net.minecraft.core.BlockPos(x, bottom, z)).is(Blocks.BEDROCK), "Flat bedrock layer must be uniform");
                for (int y = 1; y <= middleHeight; y++)
                    helper.assertTrue(chunk.getBlockState(new net.minecraft.core.BlockPos(x, bottom + y, z)).is(middle), "Flat middle layers must be uniform");
                helper.assertTrue(chunk.getBlockState(new net.minecraft.core.BlockPos(x, bottom + middleHeight + 1, z)).is(top), "Flat surface must be uniform");
                helper.assertTrue(chunk.getBlockState(new net.minecraft.core.BlockPos(x, bottom + middleHeight + 2, z)).isAir(), "No noise terrain may appear above the flat surface");
            }
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void terrainPresetsKeepTheirSettingsAndReduxBiomes(GameTestHelper helper) {
        var presets = helper.getLevel().registryAccess().registryOrThrow(Registries.WORLD_PRESET);
        for (var entry : java.util.Map.of(WorldPresets.NORMAL, "overworld",
                WorldPresets.LARGE_BIOMES, "large_biomes", WorldPresets.AMPLIFIED, "amplified").entrySet()) {
            var generator = presets.getHolderOrThrow(entry.getKey()).value().createWorldDimensions().overworld();
            var settings = ResourceKey.create(Registries.NOISE_SETTINGS, MinecraftRedux.id("continents_" + entry.getValue()));
            helper.assertTrue(generator instanceof NoiseBasedChunkGenerator noise && noise.stable(settings),
                    "World preset must retain its matching noise settings: " + entry.getKey().location());
            for (var biome : ReduxBiomes.keys()) helper.assertTrue(generator.getBiomeSource().possibleBiomes().stream().anyMatch(holder -> holder.is(biome)),
                    "Terrain preset must retain Redux biome " + biome.location());
        }
        helper.succeed();
    }
}
