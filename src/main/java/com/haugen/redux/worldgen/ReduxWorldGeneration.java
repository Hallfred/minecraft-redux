package com.haugen.redux.worldgen;

import com.haugen.redux.worldgen.placement.ReduxPlacementModifiers;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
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
        BasementPoolElement.register();
        com.haugen.redux.worldgen.tree.ReduxTreePlacers.register();
        ReduxFeatures.register();
        ReduxPlacementModifiers.register();
        com.haugen.redux.worldgen.plant.ReduxPlantFeatures.registerBiomes();
        addVegetation("bush", Biomes.PLAINS, Biomes.FOREST, Biomes.BIRCH_FOREST);
        addVegetation("wildflowers", Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.MEADOW,
                ReduxBiomes.ALPINE_MEADOWS, ReduxBiomes.DAPPLED_FOREST);
        addVegetation("dry_grass", Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS);
        addVegetation("fallen_oak", Biomes.FOREST, Biomes.FLOWER_FOREST);
        addVegetation("fallen_birch", Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST);
        addVegetation("fallen_spruce", Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA);
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.LOCAL_MODIFICATIONS,
                ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id("drops/sulfur_spring")));
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_MOUNTAIN), GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id("silver_ore")));
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id("titanium_ore")));
        // Append the oasis feature consistently across biomes in the Continental feature graph.
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(Biomes.DESERT,
                        ResourceKey.create(Registries.BIOME, MinecraftRedux.id("desert_spires")),
                        ResourceKey.create(Registries.BIOME, MinecraftRedux.id("sandstone_valley"))),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ReduxPlacedFeatures.JUNGLE_NEAR_WATER);
    }

    @SafeVarargs
    private static void addVegetation(String name, ResourceKey<Biome>... biomes) {
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(biomes), GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id("drops/" + name)));
    }
}
