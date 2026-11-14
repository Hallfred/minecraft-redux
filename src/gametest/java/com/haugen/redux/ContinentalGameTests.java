package com.haugen.redux;

import com.haugen.redux.worldgen.continent.ContinentSettings;
import com.haugen.redux.worldgen.continent.ContinentalModel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public class ContinentalGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void savingNoiseSettingsPreservesTerrainAndBiomes(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        var source = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)
                .createWorldDimensions().overworld().getBiomeSource();
        for (String prefix : new String[]{"minecraft:", "minecraft-redux:continents_"})
            for (String preset : new String[]{"overworld", "large_biomes", "amplified"}) {
                var key = ResourceKey.create(Registries.NOISE_SETTINGS, ResourceLocation.parse(prefix + preset));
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
