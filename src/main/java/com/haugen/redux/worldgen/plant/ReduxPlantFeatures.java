package com.haugen.redux.worldgen.plant;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.plant.ReduxPlants;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.*;

import java.util.List;

public final class ReduxPlantFeatures {
    public static final ResourceKey<ConfiguredFeature<?, ?>> GOLDEN = configured("golden_grass_patch");
    public static final ResourceKey<PlacedFeature> GOLDEN_PLACED = placed("golden_grass_patch");
    public static final List<ResourceKey<PlacedFeature>> ALL_PLACED = List.of(GOLDEN_PLACED);

    private ReduxPlantFeatures() {
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, MinecraftRedux.id(name));
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id(name));
    }

    private static void patch(BootstrapContext<ConfiguredFeature<?, ?>> context, ResourceKey<ConfiguredFeature<?, ?>> key,
                              BlockStateProvider states, int tries) {
        Holder<ConfiguredFeature<?, ?>> block = Holder.direct(new ConfiguredFeature<>(Feature.SIMPLE_BLOCK, new SimpleBlockConfiguration(states)));
        var placement = Holder.direct(new PlacedFeature(block, List.of(BlockPredicateFilter.forPredicate(
                net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.ONLY_IN_AIR_PREDICATE))));
        context.register(key, new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(tries, 5, 3, placement)));
    }

    public static void bootstrapConfigured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        patch(context, GOLDEN, BlockStateProvider.simple(ReduxPlants.GOLDEN_GRASS.defaultBlockState()), 32);
    }

    public static void bootstrapPlaced(BootstrapContext<PlacedFeature> context) {
        var lookup = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(GOLDEN_PLACED, new PlacedFeature(lookup.getOrThrow(GOLDEN),
                List.of(RarityFilter.onAverageOnceEvery(2), InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome())));
    }

    public static void registerBiomes() {
        // Fabric appends this after vanilla vegetation. Authored biomes sharing this placed
        // feature must also put it last, or mixed biome sources can acquire an ordering cycle.
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.WINDSWEPT_HILLS),
                GenerationStep.Decoration.VEGETAL_DECORATION, GOLDEN_PLACED);
    }
}
