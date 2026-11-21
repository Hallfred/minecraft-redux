package com.haugen.redux;

import com.haugen.redux.worldgen.continent.ContinentalClimate;
import com.haugen.redux.worldgen.continent.ContinentalModel;
import com.haugen.redux.worldgen.continent.ContinentSettings;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.ArrayList;
import java.util.List;

public class ContinentalGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void surfaceBiomeSearchCanSkipRejectedSubtrees(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var generator = (NoiseBasedChunkGenerator) registries.registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        var state = RandomState.create(generator.generatorSettings().value(), registries.lookupOrThrow(Registries.NOISE), 1234);
        var climate = ContinentalClimate.seed(state.sampler());
        var point = state.sampler().sample(0, 0, 0);
        var biomes = registries.registryOrThrow(Registries.BIOME);
        String incompatibleBiome = point.temperature() < 0 ? "sandstone_valley" : "glacial_chasm";
        var incompatible = biomes.getHolderOrThrow(ResourceKey.create(Registries.BIOME, MinecraftRedux.id(incompatibleBiome)));
        var plains = biomes.getHolderOrThrow(Biomes.PLAINS);
        var cells = new ArrayList<Pair<Climate.ParameterPoint, Holder<Biome>>>();
        for (int i = 0; i < 20; i++) {
            cells.add(Pair.of(Climate.parameters(0, 0, 0, 0, 0, i / 100F, 0), incompatible));
        }
        var restricted = MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(List.copyOf(cells)));
        helper.assertTrue(climate.surface(restricted).surfaceBiome(0, 0).equals(incompatible),
                "A palette with no eligible biome should use its nearest fallback");
        float farWeirdness = point.weirdness() < 0 ? 2 : -2;
        cells.add(Pair.of(Climate.parameters(0, 0, 0, 0, 0, farWeirdness, 0), plains));
        var mixed = MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(List.copyOf(cells)));
        helper.assertTrue(climate.surface(mixed).surfaceBiome(0, 0).equals(plains),
                "An eligible biome should win even when nearer subtrees only contain rejected biomes");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void surfaceRegionsAreIndependentOfQueryOrder(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var generator = (NoiseBasedChunkGenerator) registries.registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        var state = RandomState.create(generator.generatorSettings().value(), registries.lookupOrThrow(Registries.NOISE), 8675309);
        var surface = ContinentalClimate.seed(state.sampler()).surface((MultiNoiseBiomeSource) generator.getBiomeSource());
        var points = new ArrayList<Long>();
        for (int z = -640; z <= 640; z += 160) for (int x = -480; x <= 480; x += 160) {
            points.add(net.minecraft.world.level.ChunkPos.asLong(x, z));
        }
        var expected = points.stream().map(point -> surface.surfaceBiome(net.minecraft.world.level.ChunkPos.getX(point),
                net.minecraft.world.level.ChunkPos.getZ(point))).toList();
        helper.assertTrue(expected.stream().distinct().count() > 5, "Sampling missed regional biome boundaries");
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            for (int i = points.size() - 1; i >= 0; i--) {
                long point = points.get(i);
                var biome = surface.surfaceBiome(net.minecraft.world.level.ChunkPos.getX(point),
                        net.minecraft.world.level.ChunkPos.getZ(point));
                if (!biome.equals(expected.get(i))) throw new AssertionError("Query order changed a surface biome at " + point);
            }
        }).join();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void savingNoiseSettingsPreservesTerrainAndBiomes(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        var source = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)
                .createWorldDimensions().overworld().getBiomeSource();
        for (String prefix : new String[]{"minecraft:", "minecraft-redux:continents_"}) {
            var key = ResourceKey.create(Registries.NOISE_SETTINGS, ResourceLocation.parse(prefix + "overworld"));
            var original = registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key);
            var saved = NoiseGeneratorSettings.DIRECT_CODEC.encodeStart(ops, original).getOrThrow();
            var restored = NoiseGeneratorSettings.DIRECT_CODEC.parse(ops, saved).getOrThrow();
            var before = RandomState.create(original, registries.lookupOrThrow(Registries.NOISE), 1234);
            var after = RandomState.create(restored, registries.lookupOrThrow(Registries.NOISE), 1234);
            var originalGenerator = new NoiseBasedChunkGenerator(source, Holder.direct(original));
            var restoredGenerator = new NoiseBasedChunkGenerator(source, Holder.direct(restored));
            for (int[] point : new int[][]{{0, 0}, {-17, 16}, {1600, 3200}, {29999996, -29999996}}) {
                int x = point[0], z = point[1];
                helper.assertTrue(originalGenerator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, helper.getLevel(), before)
                                == restoredGenerator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, helper.getLevel(), after),
                        "Saving noise settings changed terrain for " + key.location());
                for (int y : new int[]{-48, 64, 256}) helper.assertTrue(
                        source.getNoiseBiome(x >> 2, y >> 2, z >> 2, before.sampler())
                                .equals(source.getNoiseBiome(x >> 2, y >> 2, z >> 2, after.sampler())),
                        "Saving noise settings changed a surface or cave biome for " + key.location());
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void geographyIsIndependentOfThreadsOrderAndOtherWorldSeeds(GameTestHelper helper) {
        int[][] points = {{0, 0}, {-1, -1}, {15, 16}, {16, 15}, {-30000000, 29999999}, {29999999, -30000000}, {11200, 13504}};
        var model = new ContinentalModel(1234, ContinentSettings.DEFAULT);
        var expected = java.util.Arrays.stream(points).map(p -> model.sample(p[0], p[1])).toList();
        var tasks = java.util.stream.IntStream.range(0, 8).mapToObj(task -> java.util.concurrent.CompletableFuture.runAsync(() -> {
            var otherWorld = new ContinentalModel(task, ContinentSettings.DEFAULT);
            for (int i = points.length - 1; i >= 0; i--) {
                otherWorld.sample(points[i][0], points[i][1]);
                if (!expected.get(i).equals(model.sample(points[i][0], points[i][1])))
                    throw new AssertionError("Concurrent or reordered sampling changed geography");
            }
        })).toList();
        java.util.concurrent.CompletableFuture.allOf(tasks.toArray(java.util.concurrent.CompletableFuture[]::new)).join();
        helper.assertTrue(!expected.getFirst().equals(new ContinentalModel(4321, ContinentSettings.DEFAULT).sample(0, 0)),
                "Different seeds must produce different geography");
        helper.succeed();
    }
}
