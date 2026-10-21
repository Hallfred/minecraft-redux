package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.worldgen.tree.PalmTrunkPlacer;
import com.haugen.redux.worldgen.tree.PalmFoliagePlacer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleRandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import java.util.List;

public final class ReduxConfiguredFeatures {
    public static final ResourceKey<ConfiguredFeature<?, ?>> PALM = key("palm");
    public static final ResourceKey<ConfiguredFeature<?, ?>> PALM_ORIGINAL = key("palm_original");
    public static final ResourceKey<ConfiguredFeature<?, ?>> PALM_STRAIGHT = key("palm_straight");
    public static final ResourceKey<ConfiguredFeature<?, ?>> PALM_WROUGHT = key("palm_wrought");
    public static final ResourceKey<ConfiguredFeature<?, ?>> PALM_MESSY = key("palm_messy");
    public static final List<ResourceKey<ConfiguredFeature<?, ?>>> ALL = List.of(
            PALM_ORIGINAL, PALM_STRAIGHT, PALM_WROUGHT, PALM_MESSY, PALM,
            com.haugen.redux.plant.ReduxPlantFeatures.GOLDEN, com.haugen.redux.plant.ReduxPlantFeatures.TUMBLE,
            com.haugen.redux.plant.ReduxPlantFeatures.PEAR, com.haugen.redux.plant.ReduxPlantFeatures.FLOWER);
    private ReduxConfiguredFeatures() {}
    private static ResourceKey<ConfiguredFeature<?, ?>> key(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, MinecraftRedux.id(name));
    }
    private static void tree(BootstrapContext<ConfiguredFeature<?, ?>> context,
            ResourceKey<ConfiguredFeature<?, ?>> key, String variant) {
        context.register(key, new ConfiguredFeature<>(Feature.TREE,
                new TreeConfiguration.TreeConfigurationBuilder(
                        BlockStateProvider.simple(ReduxBlocks.PALM_LOG), new PalmTrunkPlacer(variant),
                        BlockStateProvider.simple(ReduxBlocks.PALM_LEAVES), new PalmFoliagePlacer(variant),
                        new TwoLayersFeatureSize(0, 0, 0)).ignoreVines().build()));
    }
    public static void bootstrap(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        com.haugen.redux.plant.ReduxPlantFeatures.bootstrapConfigured(context);
        tree(context, PALM_ORIGINAL, "original");
        tree(context, PALM_STRAIGHT, "straight");
        tree(context, PALM_WROUGHT, "wrought");
        tree(context, PALM_MESSY, "messy");
        var lookup = context.lookup(Registries.CONFIGURED_FEATURE);
        List<Holder<PlacedFeature>> variants = List.of(
                Holder.direct(new PlacedFeature(lookup.getOrThrow(PALM_ORIGINAL), List.of())),
                Holder.direct(new PlacedFeature(lookup.getOrThrow(PALM_STRAIGHT), List.of())),
                Holder.direct(new PlacedFeature(lookup.getOrThrow(PALM_WROUGHT), List.of())),
                Holder.direct(new PlacedFeature(lookup.getOrThrow(PALM_MESSY), List.of())));
        context.register(PALM, new ConfiguredFeature<>(Feature.SIMPLE_RANDOM_SELECTOR,
                new SimpleRandomFeatureConfiguration(HolderSet.direct(variants))));
    }
}
