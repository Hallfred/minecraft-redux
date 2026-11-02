package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.concurrent.CompletableFuture;

public class ReduxRecipeProvider extends FabricRecipeProvider {
    public ReduxRecipeProvider(
            FabricDataOutput output,
            CompletableFuture<HolderLookup.Provider> registryLookup
    ) {
        super(output, registryLookup);
    }

    private static void stonecutting(RecipeOutput output, RecipeCategory category, ItemLike result, Block base, int count) {
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(base), category, result, count)
                .unlockedBy(getHasName(base), has(base))
                .save(output, MinecraftRedux.id(getConversionRecipeName(result, base) + "_stonecutting"));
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
    public void buildRecipes(RecipeOutput output) {
        var steel = com.haugen.redux.content.steel.SteelContent.INGOT;
        var nugget = com.haugen.redux.content.steel.SteelContent.NUGGET;
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, com.haugen.redux.content.steel.SteelContent.MATTOCK)
                .pattern("III").pattern("IS ").pattern(" S ")
                .define('I', steel).define('S', Items.STICK)
                .unlockedBy("has_steel_ingot", has(steel)).save(output, MinecraftRedux.id("steel_mattock"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, com.haugen.redux.content.steel.SteelContent.COMPOUND_BOW)
                .pattern("NSR").pattern("SIR").pattern("NSR")
                .define('N', nugget).define('S', Items.STICK).define('I', steel).define('R', Items.STRING)
                .unlockedBy("has_steel_ingot", has(steel)).save(output, MinecraftRedux.id("compound_bow"));
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(Items.IRON_INGOT), RecipeCategory.MISC, steel, 0.1F, 100)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(output, MinecraftRedux.id("steel_ingot_from_blasting"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, nugget, 9).requires(steel)
                .unlockedBy("has_steel_ingot", has(steel)).save(output, MinecraftRedux.id("steel_nugget"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, steel)
                .pattern("###").pattern("###").pattern("###").define('#', nugget)
                .unlockedBy("has_steel_nugget", has(nugget)).save(output, MinecraftRedux.id("steel_ingot_from_nuggets"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.SHEARS)
                .pattern(" #").pattern("# ").define('#', steel)
                .unlockedBy("has_steel_ingot", has(steel))
                .save(output, ResourceLocation.withDefaultNamespace("shears"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, Items.FLINT_AND_STEEL)
                .requires(Items.FLINT).requires(steel)
                .unlockedBy("has_steel_ingot", has(steel))
                .save(output, ResourceLocation.withDefaultNamespace("flint_and_steel"));
        for (var log : java.util.List.of(Items.DARK_OAK_LOG, Items.ACACIA_LOG, com.haugen.redux.content.wood.WoodContent.CYPRESS.log.asItem())) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.OAK_PLANKS, 4)
                    .requires(log).group("planks")
                    .unlockedBy("has_log", has(log))
                    .save(output, MinecraftRedux.id("oak_planks_from_" + BuiltInRegistries.ITEM.getKey(log).getPath()));
        }
        for (var set : WoodContent.sets()) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, set.planks(), 4)
                    .requires(set.log()).group("planks")
                    .unlockedBy("has_" + set.name() + "_log", has(set.log()))
                    .save(output, MinecraftRedux.id(set.name() + "_planks"));
            generateRecipes(output, MaterialFamilies.wood(set), net.minecraft.world.flag.FeatureFlags.VANILLA_SET);
        }
        for (var set : StoneContent.sets()) {
            generateRecipes(output, MaterialFamilies.stone(set), net.minecraft.world.flag.FeatureFlags.VANILLA_SET);
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, set.stairs(), set.base(), 1);
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, set.slab(), set.base(), 2);
            stonecutting(output, RecipeCategory.DECORATIONS, set.wall(), set.base(), 1);
        }
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, com.haugen.redux.content.plant.ReduxPlants.GRAPE_SEEDS)
                .requires(com.haugen.redux.content.plant.ReduxPlants.GRAPES)
                .unlockedBy("has_grapes", has(com.haugen.redux.content.plant.ReduxPlants.GRAPES))
                .save(output, MinecraftRedux.id("grape_seeds"));

        hangingSign(output, Items.OAK_HANGING_SIGN, Blocks.OAK_LOG);
        hangingSign(output, Items.SPRUCE_HANGING_SIGN, Blocks.SPRUCE_LOG);
        hangingSign(output, Items.BIRCH_HANGING_SIGN, Blocks.BIRCH_LOG);
        hangingSign(output, Items.JUNGLE_HANGING_SIGN, Blocks.JUNGLE_LOG);
        hangingSign(output, Items.MANGROVE_HANGING_SIGN, Blocks.MANGROVE_LOG);
        hangingSign(output, Items.CHERRY_HANGING_SIGN, Blocks.CHERRY_LOG);
        hangingSign(output, Items.CRIMSON_HANGING_SIGN, Blocks.CRIMSON_STEM);
        hangingSign(output, Items.WARPED_HANGING_SIGN, Blocks.WARPED_STEM);
        hangingSign(output, Items.BAMBOO_HANGING_SIGN, Blocks.BAMBOO_BLOCK);
    }

    @Override
    protected ResourceLocation getRecipeIdentifier(ResourceLocation identifier) {
        // Keep explicit vanilla override IDs; Redux recipes already use MinecraftRedux.id.
        return identifier;
    }
}
