package com.haugen.redux.plant;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.PricklyPearBlock;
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
    public static final ResourceKey<ConfiguredFeature<?, ?>> TUMBLE = configured("tumbleweed_patch");
    public static final ResourceKey<ConfiguredFeature<?, ?>> PEAR = configured("prickly_pear_patch");
    public static final ResourceKey<ConfiguredFeature<?, ?>> FLOWER = configured("flowering_cactus_patch");
    public static final List<ResourceKey<ConfiguredFeature<?, ?>>> ALL_CONFIGURED = List.of(GOLDEN, TUMBLE, PEAR, FLOWER);
    public static final ResourceKey<PlacedFeature> GOLDEN_PLACED = placed("golden_grass_patch");
    public static final ResourceKey<PlacedFeature> TUMBLE_PLACED = placed("tumbleweed_patch");
    public static final ResourceKey<PlacedFeature> PEAR_PLACED = placed("prickly_pear_patch");
    public static final ResourceKey<PlacedFeature> FLOWER_PLACED = placed("flowering_cactus_patch");
    public static final List<ResourceKey<PlacedFeature>> ALL_PLACED = List.of(GOLDEN_PLACED, TUMBLE_PLACED, PEAR_PLACED, FLOWER_PLACED);
    private ReduxPlantFeatures() {}
    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) { return ResourceKey.create(Registries.CONFIGURED_FEATURE, MinecraftRedux.id(name)); }
    private static ResourceKey<PlacedFeature> placed(String name) { return ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id(name)); }
    private static void patch(BootstrapContext<ConfiguredFeature<?, ?>> context, ResourceKey<ConfiguredFeature<?, ?>> key,
                              net.minecraft.world.level.block.state.BlockState state, int tries) {
        Holder<ConfiguredFeature<?, ?>> block = Holder.direct(new ConfiguredFeature<>(Feature.SIMPLE_BLOCK, new SimpleBlockConfiguration(BlockStateProvider.simple(state))));
        var placement = Holder.direct(new PlacedFeature(block, List.of(BlockPredicateFilter.forPredicate(
                net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.ONLY_IN_AIR_PREDICATE))));
        context.register(key, new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(tries, 5, 3, placement)));
    }
    public static void bootstrapConfigured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        patch(context, GOLDEN, ReduxPlants.GOLDEN_GRASS.defaultBlockState(), 32);
        patch(context, TUMBLE, ReduxPlants.TUMBLEWEED.defaultBlockState(), 12);
        patch(context, PEAR, ReduxPlants.PRICKLY_PEAR.defaultBlockState().setValue(PricklyPearBlock.AGE, 3), 8);
        patch(context, FLOWER, ReduxPlants.FLOWERING_CACTUS.defaultBlockState().setValue(PricklyPearBlock.AGE, 3).setValue(PricklyPearBlock.VARIANT, 1), 8);
    }
    public static void bootstrapPlaced(BootstrapContext<PlacedFeature> context) {
        var lookup = context.lookup(Registries.CONFIGURED_FEATURE);
        for (int i = 0; i < ALL_PLACED.size(); i++) context.register(ALL_PLACED.get(i), new PlacedFeature(
                lookup.getOrThrow(ALL_CONFIGURED.get(i)), List.of(RarityFilter.onAverageOnceEvery(i == 0 ? 2 : 6),
                InSquarePlacement.spread(), HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG), BiomeFilter.biome())));
    }
    public static void registerBiomes() {
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.WINDSWEPT_HILLS),
                GenerationStep.Decoration.VEGETAL_DECORATION, GOLDEN_PLACED);
        for (var key : List.of(TUMBLE_PLACED, PEAR_PLACED, FLOWER_PLACED))
            BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS),
                    GenerationStep.Decoration.VEGETAL_DECORATION, key);
    }
}
