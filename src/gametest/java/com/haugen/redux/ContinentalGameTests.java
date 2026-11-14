package com.haugen.redux;

import com.haugen.redux.worldgen.continent.ContinentSettings;
import com.haugen.redux.worldgen.continent.ContinentalDensity;
import com.haugen.redux.worldgen.continent.ContinentalModel;
import com.haugen.redux.worldgen.continent.ContinentalStrongholds;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;

public class ContinentalGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void savedLegacySettingsKeepTheirGeographyAndStrongholdRings(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var noises = registries.lookupOrThrow(Registries.NOISE);
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var legacy = RandomState.create(settings, noises, 1234);
        helper.assertTrue(ContinentalDensity.model(legacy) == null, "Legacy saves must not acquire continents");
        var source = net.minecraft.world.level.biome.BiomeSource.CODEC.parse(registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),
                com.google.gson.JsonParser.parseString("{\"type\":\"minecraft:multi_noise\",\"preset\":\"minecraft:overworld\"}")).getOrThrow();
        var structures = ChunkGeneratorStructureState.createForNormal(legacy, 1234, source, registries.lookupOrThrow(Registries.STRUCTURE_SET));
        helper.assertTrue(structures.possibleStructureSets().stream().anyMatch(set -> set.value().placement() instanceof ConcentricRingsStructurePlacement),
                "Legacy saves must retain finite stronghold rings");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void continentalSettingsRoundTripAndScopeStructurePlacement(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        for (String preset : new String[]{"overworld", "large_biomes", "amplified"}) {
            var key = ResourceKey.create(Registries.NOISE_SETTINGS, MinecraftRedux.id("continents_" + preset));
            var original = registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key);
            var saved = NoiseGeneratorSettings.DIRECT_CODEC.encodeStart(ops, original).getOrThrow();
            var restored = NoiseGeneratorSettings.DIRECT_CODEC.parse(ops, saved).getOrThrow();
            var state = RandomState.create(restored, registries.lookupOrThrow(Registries.NOISE), 1234);
            var model = ContinentalDensity.model(state);
            helper.assertTrue(model != null && model.settings().equals(ContinentSettings.DEFAULT), "Continental config must survive saving");
            var source = registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)
                    .createWorldDimensions().overworld().getBiomeSource();
            var structures = ChunkGeneratorStructureState.createForNormal(state, 1234, source, registries.lookupOrThrow(Registries.STRUCTURE_SET));
            helper.assertTrue(structures.possibleStructureSets().stream().anyMatch(set -> set.value().placement() instanceof ContinentalStrongholds),
                    "Continental worlds need infinite continent-based strongholds");
            helper.assertTrue(structures.possibleStructureSets().stream().noneMatch(set -> set.value().placement() instanceof ConcentricRingsStructurePlacement),
                    "Continental strongholds must not also use the legacy rings");
            var actual = state.sampler().sample(400, 16, 800);
            var before = RandomState.create(original, registries.lookupOrThrow(Registries.NOISE), 1234).sampler().sample(400, 16, 800);
            helper.assertTrue(actual.equals(before), "Reloading changed the climate");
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
