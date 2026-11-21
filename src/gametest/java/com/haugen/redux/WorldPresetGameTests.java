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
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.tags.WorldPresetTags;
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
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.block.Blocks;

public class WorldPresetGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void disabledPresetsAreHiddenAndServersUseNormal(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var presets = registries.registryOrThrow(Registries.WORLD_PRESET);
        for (var tag : java.util.List.of(WorldPresetTags.NORMAL, WorldPresetTags.EXTENDED)) {
            var choices = presets.getTag(tag).orElseThrow();
            helper.assertTrue(choices.contains(presets.getHolderOrThrow(WorldPresets.NORMAL)), "World creation lost Normal");
            for (var key : java.util.List.of(WorldPresets.LARGE_BIOMES, WorldPresets.AMPLIFIED)) {
                helper.assertTrue(!choices.contains(presets.getHolderOrThrow(key)), "World creation exposes " + key.location());
            }
        }
        var normal = presets.getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        var expected = ((NoiseBasedChunkGenerator) normal).generatorSettings();
        for (String type : java.util.List.of("minecraft:large_biomes", "large_biomes", "minecraft:amplified", "amplified", "largebiomes")) {
            var properties = new java.util.Properties();
            properties.setProperty("level-type", type);
            var generator = new DedicatedServerProperties(properties).createDimensions(registries).overworld();
            helper.assertTrue(generator instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().equals(expected),
                    "Dedicated server did not use Normal for " + type);
        }
        var flat = new java.util.Properties();
        flat.setProperty("level-type", "minecraft:flat");
        helper.assertTrue(new DedicatedServerProperties(flat).createDimensions(registries).overworld() instanceof FlatLevelSource,
                "Dedicated server lost Superflat");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sharedClimatePaletteRoundTripsWithoutMovingBiomeBoundaries(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var palette = registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getOrThrow(ResourceKey.create(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST, MinecraftRedux.id("continental")));
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        var codec = MultiNoiseBiomeSourceParameterList.DIRECT_CODEC;
        var restored = codec.parse(ops, codec.encodeStart(ops, palette).getOrThrow()).getOrThrow();
        helper.assertTrue(palette.parameters().values().equals(restored.parameters().values()),
                "Registry serialization changed climate intervals or biome assignments");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void noiseWorldsOrderFeaturesAfterFabricBiomeModifications(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var presets = registries.registryOrThrow(Registries.WORLD_PRESET);
        var generator = presets.getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions().overworld();
        net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(
                generator.getBiomeSource().possibleBiomes().stream().toList(),
                biome -> generator.getBiomeGenerationSettings(biome).features(), true);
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
        checkFlatLayers(helper, baked, 2, Blocks.DIRT, Blocks.GRASS_BLOCK);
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
        checkFlatLayers(helper, customGenerator, 7, Blocks.SANDSTONE, Blocks.SAND);
        helper.assertTrue(customGenerator.getBiomeSource().getNoiseBiome(0, 0, 0, helper.getLevel().getChunkSource().randomState().sampler())
                .is(Biomes.DESERT), "Customized Superflat must keep its selected biome");
        for (var key : java.util.List.of(WorldPresets.NORMAL,
                WorldPresets.SINGLE_BIOME_SURFACE, WorldPresets.DEBUG)) {
            var selected = presets.getHolderOrThrow(key).value().createWorldDimensions();
            var effective = selected.bake(loaded).dimensions().getOrThrow(LevelStem.OVERWORLD).generator();
            var ops = registries.createSerializationContext(JsonOps.INSTANCE);
            helper.assertTrue(net.minecraft.world.level.chunk.ChunkGenerator.CODEC.encodeStart(ops, effective).getOrThrow()
                            .equals(net.minecraft.world.level.chunk.ChunkGenerator.CODEC.encodeStart(ops, selected.overworld()).getOrThrow()),
                    "Datapack dimension loading changed the selected generator configuration for " + key.location());
        }
        helper.succeed();
    }

    private static void checkFlatLayers(GameTestHelper helper, net.minecraft.world.level.chunk.ChunkGenerator generator, int middleHeight,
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

}
