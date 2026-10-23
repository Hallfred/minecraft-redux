package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceLocation;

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

        hangingSign(output, Items.OAK_HANGING_SIGN, Blocks.OAK_LOG);
        hangingSign(output, Items.SPRUCE_HANGING_SIGN, Blocks.SPRUCE_LOG);
        hangingSign(output, Items.BIRCH_HANGING_SIGN, Blocks.BIRCH_LOG);
        hangingSign(output, Items.DARK_OAK_HANGING_SIGN, Blocks.DARK_OAK_LOG);
        hangingSign(output, Items.MANGROVE_HANGING_SIGN, Blocks.MANGROVE_LOG);
        hangingSign(output, Items.CHERRY_HANGING_SIGN, Blocks.CHERRY_LOG);
        hangingSign(output, Items.CRIMSON_HANGING_SIGN, Blocks.CRIMSON_STEM);
        hangingSign(output, Items.WARPED_HANGING_SIGN, Blocks.WARPED_STEM);
        hangingSign(output, Items.BAMBOO_HANGING_SIGN, Blocks.BAMBOO_BLOCK);
    }

    private static void hangingSign(RecipeOutput output, Item sign, Block log) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, sign, 6)
                .define('X', Items.CHAIN)
                .define('#', log)
                .pattern("X X")
                .pattern("###")
                .pattern("###")
                .group("hanging_sign")
                .unlockedBy("has_log", has(log))
                .save(output, BuiltInRegistries.ITEM.getKey(sign));
    }

    @Override
    protected ResourceLocation getRecipeIdentifier(ResourceLocation identifier) {
        // Keep explicit vanilla override IDs; Redux recipes already use MinecraftRedux.id.
        return identifier;
    }
}
