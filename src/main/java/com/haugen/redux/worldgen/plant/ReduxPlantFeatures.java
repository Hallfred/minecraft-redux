package com.haugen.redux.worldgen.plant;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.PricklyPearBlock;
import com.haugen.redux.content.plant.ReduxPlants;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.placement.*;

import java.util.List;

public final class ReduxPlantFeatures {
    public static final ResourceKey<ConfiguredFeature<?, ?>> GOLDEN = configured("golden_grass_patch");
    public static final ResourceKey<ConfiguredFeature<?, ?>> PEAR = configured("prickly_pear_patch");
    public static final List<ResourceKey<ConfiguredFeature<?, ?>>> ALL_CONFIGURED = List.of(GOLDEN, PEAR);
    public static final ResourceKey<PlacedFeature> GOLDEN_PLACED = placed("golden_grass_patch");
    public static final ResourceKey<PlacedFeature> PEAR_PLACED = placed("prickly_pear_patch");
    public static final List<ResourceKey<PlacedFeature>> ALL_PLACED = List.of(GOLDEN_PLACED, PEAR_PLACED);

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
        var pears = SimpleWeightedRandomList.<BlockState>builder();
        for (int variant = 0; variant < 2; variant++)
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                pears.add(ReduxPlants.PRICKLY_PEAR.defaultBlockState().setValue(PricklyPearBlock.AGE, 3)
                        .setValue(PricklyPearBlock.VARIANT, variant).setValue(PricklyPearBlock.FACING, facing), 1);
            }
        patch(context, PEAR, new WeightedStateProvider(pears), 8);
    }

    public static void bootstrapPlaced(BootstrapContext<PlacedFeature> context) {
        var lookup = context.lookup(Registries.CONFIGURED_FEATURE);
        for (int i = 0; i < ALL_PLACED.size(); i++)
            context.register(ALL_PLACED.get(i), new PlacedFeature(
                    lookup.getOrThrow(ALL_CONFIGURED.get(i)), List.of(RarityFilter.onAverageOnceEvery(i == 0 ? 2 : 6),
                    InSquarePlacement.spread(), HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG), BiomeFilter.biome())));
    }

    public static void registerBiomes() {
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.WINDSWEPT_HILLS),
                GenerationStep.Decoration.VEGETAL_DECORATION, GOLDEN_PLACED);
        for (var key : List.of(PEAR_PLACED))
            BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS),
                    GenerationStep.Decoration.VEGETAL_DECORATION, key);
    }
}
