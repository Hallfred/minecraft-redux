package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;

import java.util.concurrent.CompletableFuture;

public class ReduxRecipeProvider extends FabricRecipeProvider {
    public ReduxRecipeProvider(
            FabricDataOutput output,
            CompletableFuture<HolderLookup.Provider> registryLookup
    ) {
        super(output, registryLookup);
    }

    @Override
    public void buildRecipes(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(
                        RecipeCategory.BUILDING_BLOCKS,
                        ReduxBlocks.PALM_PLANKS,
                        4
                )
                .requires(ReduxBlocks.PALM_LOG)
                .group("planks")
                .unlockedBy("has_palm_log", has(ReduxBlocks.PALM_LOG))
                .save(output, MinecraftRedux.id("palm_planks"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, com.haugen.redux.plant.ReduxPlants.GRAPE_SEEDS)
                .requires(com.haugen.redux.plant.ReduxPlants.GRAPES)
                .unlockedBy("has_grapes", has(com.haugen.redux.plant.ReduxPlants.GRAPES))
                .save(output, MinecraftRedux.id("grape_seeds"));
    }
}