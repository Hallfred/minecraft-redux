package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.placement.NearSurfaceWaterFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.placement.*;

import java.util.List;

public final class ReduxPlacedFeatures {
    public static final ResourceKey<PlacedFeature> JUNGLE_NEAR_WATER = ResourceKey.create(
            Registries.PLACED_FEATURE, MinecraftRedux.id("jungle_near_water"));

    private ReduxPlacedFeatures() {
    }

    public static void bootstrap(BootstrapContext<PlacedFeature> context) {
        com.haugen.redux.worldgen.plant.ReduxPlantFeatures.bootstrapPlaced(context);
        var configured = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(JUNGLE_NEAR_WATER, new PlacedFeature(
                configured.getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, MinecraftRedux.id("jungle_trees"))),
                List.of(
                        CountPlacement.of(1),
                        InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG),
                        BiomeFilter.biome(),
                        BlockPredicateFilter.forPredicate(BlockPredicate.wouldSurvive(
                                Blocks.JUNGLE_SAPLING.defaultBlockState(), BlockPos.ZERO)),
                        new NearSurfaceWaterFilter(5, 4)
                )));
    }
}
