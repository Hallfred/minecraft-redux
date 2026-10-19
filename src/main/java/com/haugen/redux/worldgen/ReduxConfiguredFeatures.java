package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.worldgen.tree.PalmTrunkPlacer;
import com.haugen.redux.worldgen.tree.PalmFoliagePlacer;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

public final class ReduxConfiguredFeatures {
    public static final ResourceKey<ConfiguredFeature<?, ?>> PALM = ResourceKey.create(
            Registries.CONFIGURED_FEATURE, MinecraftRedux.id("palm"));

    private ReduxConfiguredFeatures() {}

    public static void bootstrap(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(PALM, new ConfiguredFeature<>(Feature.TREE,
                new TreeConfiguration.TreeConfigurationBuilder(
                        BlockStateProvider.simple(ReduxBlocks.PALM_LOG),
                        new PalmTrunkPlacer(),
                        BlockStateProvider.simple(ReduxBlocks.PALM_LEAVES),
                        new PalmFoliagePlacer(),
                        new TwoLayersFeatureSize(0, 0, 0))
                        .ignoreVines()
                        .build()));
    }
}
