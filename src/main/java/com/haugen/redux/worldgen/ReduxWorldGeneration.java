package com.haugen.redux.worldgen;

import com.haugen.redux.worldgen.placement.ReduxPlacementModifiers;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;

public final class ReduxWorldGeneration {
    private ReduxWorldGeneration() {
    }

    /**
     * Call once from the common mod initializer, after block registration.
     */
    public static void register() {
        com.haugen.redux.worldgen.continent.ContinentalDensity.register();
        CalanchiSurfaceCondition.register();
        BasementPoolElement.register();
        com.haugen.redux.worldgen.tree.ReduxTreePlacers.register();
        ReduxFeatures.register();
        ReduxPlacementModifiers.register();
        com.haugen.redux.worldgen.plant.ReduxPlantFeatures.registerBiomes();
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(Biomes.DESERT),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ReduxPlacedFeatures.PALM_NEAR_WATER);
    }
}
