package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.worldgen.placement.NearSurfaceWaterFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import java.util.List;

public final class ReduxPlacedFeatures {
    public static final ResourceKey<PlacedFeature> PALM_NEAR_WATER = ResourceKey.create(
            Registries.PLACED_FEATURE, MinecraftRedux.id("palm_near_water"));
    private ReduxPlacedFeatures() {}

    public static void bootstrap(BootstrapContext<PlacedFeature> context) {
        com.haugen.redux.worldgen.plant.ReduxPlantFeatures.bootstrapPlaced(context);
        var configured = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(PALM_NEAR_WATER, new PlacedFeature(
                configured.getOrThrow(ReduxConfiguredFeatures.PALM),
                List.of(
                        CountPlacement.of(1),
                        InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG),
                        BiomeFilter.biome(),
                        BlockPredicateFilter.forPredicate(BlockPredicate.wouldSurvive(
                                ReduxBlocks.PALM_SAPLING.defaultBlockState(), BlockPos.ZERO)),
                        new NearSurfaceWaterFilter(5, 4)
                )));
    }
}
