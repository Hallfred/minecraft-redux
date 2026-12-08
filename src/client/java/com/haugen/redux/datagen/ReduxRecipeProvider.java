package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.blackbronze.BlackBronzeContent;
import com.haugen.redux.content.titanium.TitaniumContent;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxItems;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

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
        var stoneToolMaterial = Ingredient.of(ItemTags.STONE_TOOL_MATERIALS);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Items.STONE_SWORD)
                .pattern("F").pattern("C").pattern("S")
                .define('F', Items.FLINT).define('C', stoneToolMaterial).define('S', Items.STICK)
                .unlockedBy("has_flint", has(Items.FLINT))
                .save(output, ResourceLocation.withDefaultNamespace("stone_sword"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.STONE_PICKAXE)
                .pattern("CFC").pattern(" S ").pattern(" S ")
                .define('F', Items.FLINT).define('C', stoneToolMaterial).define('S', Items.STICK)
                .unlockedBy("has_flint", has(Items.FLINT))
                .save(output, ResourceLocation.withDefaultNamespace("stone_pickaxe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.STONE_AXE)
                .pattern("FC").pattern("CS").pattern(" S")
                .define('F', Items.FLINT).define('C', stoneToolMaterial).define('S', Items.STICK)
                .unlockedBy("has_flint", has(Items.FLINT))
                .save(output, ResourceLocation.withDefaultNamespace("stone_axe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.STONE_HOE)
                .pattern("FC").pattern(" S").pattern(" S")
                .define('F', Items.FLINT).define('C', stoneToolMaterial).define('S', Items.STICK)
                .unlockedBy("has_flint", has(Items.FLINT))
                .save(output, ResourceLocation.withDefaultNamespace("stone_hoe"));

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.STONE_SHOVEL)
                .pattern("F").pattern("S").pattern("S")
                .define('F', Items.FLINT).define('S', Items.STICK)
                .unlockedBy("has_flint", has(Items.FLINT))
                .save(output, ResourceLocation.withDefaultNamespace("stone_shovel"));

        var blackBronze = BlackBronzeContent.INGOT;
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, blackBronze, 4)
                .requires(Items.COPPER_INGOT, 3).requires(Items.GOLD_INGOT)
                .unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT))
                .save(output, MinecraftRedux.id("black_bronze_ingot"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, BlackBronzeContent.SWORD)
                .pattern("#").pattern("#").pattern("S")
                .define('#', blackBronze).define('S', Items.STICK)
                .unlockedBy("has_black_bronze_ingot", has(blackBronze))
                .save(output, MinecraftRedux.id("black_bronze_sword"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, BlackBronzeContent.PICKAXE)
                .pattern("###").pattern(" S ").pattern(" S ")
                .define('#', blackBronze).define('S', Items.STICK)
                .unlockedBy("has_black_bronze_ingot", has(blackBronze))
                .save(output, MinecraftRedux.id("black_bronze_pickaxe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, BlackBronzeContent.AXE)
                .pattern("##").pattern("#S").pattern(" S")
                .define('#', blackBronze).define('S', Items.STICK)
                .unlockedBy("has_black_bronze_ingot", has(blackBronze))
                .save(output, MinecraftRedux.id("black_bronze_axe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, BlackBronzeContent.SHOVEL)
                .pattern("#").pattern("S").pattern("S")
                .define('#', blackBronze).define('S', Items.STICK)
                .unlockedBy("has_black_bronze_ingot", has(blackBronze))
                .save(output, MinecraftRedux.id("black_bronze_shovel"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, BlackBronzeContent.HOE)
                .pattern("##").pattern(" S").pattern(" S")
                .define('#', blackBronze).define('S', Items.STICK)
                .unlockedBy("has_black_bronze_ingot", has(blackBronze))
                .save(output, MinecraftRedux.id("black_bronze_hoe"));

        SimpleCookingRecipeBuilder.smelting(Ingredient.of(TitaniumContent.RAW), RecipeCategory.MISC, TitaniumContent.INGOT, 0.7F, 200)
                .unlockedBy("has_raw_titanium", has(TitaniumContent.RAW))
                .save(output, MinecraftRedux.id("titanium_ingot_from_smelting_raw_titanium"));
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(TitaniumContent.RAW), RecipeCategory.MISC, TitaniumContent.INGOT, 0.7F, 100)
                .unlockedBy("has_raw_titanium", has(TitaniumContent.RAW))
                .save(output, MinecraftRedux.id("titanium_ingot_from_blasting_raw_titanium"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, TitaniumContent.SWORD)
                .pattern("I").pattern("I").pattern("S")
                .define('I', TitaniumContent.INGOT).define('S', Items.STICK)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_sword"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TitaniumContent.PICKAXE)
                .pattern("III").pattern(" S ").pattern(" S ")
                .define('I', TitaniumContent.INGOT).define('S', Items.STICK)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_pickaxe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TitaniumContent.AXE)
                .pattern("II").pattern("IS").pattern(" S")
                .define('I', TitaniumContent.INGOT).define('S', Items.STICK)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_axe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TitaniumContent.SHOVEL)
                .pattern("I").pattern("S").pattern("S")
                .define('I', TitaniumContent.INGOT).define('S', Items.STICK)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_shovel"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TitaniumContent.HOE)
                .pattern("II").pattern(" S").pattern(" S")
                .define('I', TitaniumContent.INGOT).define('S', Items.STICK)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_hoe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, TitaniumContent.HELMET)
                .pattern("III").pattern("I I")
                .define('I', TitaniumContent.INGOT)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_helmet"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, TitaniumContent.CHESTPLATE)
                .pattern("I I").pattern("III").pattern("III")
                .define('I', TitaniumContent.INGOT)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_chestplate"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, TitaniumContent.LEGGINGS)
                .pattern("III").pattern("I I").pattern("I I")
                .define('I', TitaniumContent.INGOT)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_leggings"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, TitaniumContent.BOOTS)
                .pattern("I I").pattern("I I")
                .define('I', TitaniumContent.INGOT)
                .unlockedBy("has_titanium_ingot", has(TitaniumContent.INGOT))
                .save(output, MinecraftRedux.id("titanium_boots"));

        var rawSilver = ReduxItems.RAW_SILVER.get();
        var silverIngot = ReduxItems.SILVER_INGOT.get();
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(rawSilver), RecipeCategory.MISC, silverIngot, 0.7F, 200)
                .unlockedBy("has_raw_silver", has(rawSilver))
                .save(output, MinecraftRedux.id("silver_ingot_from_smelting_raw_silver"));
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(rawSilver), RecipeCategory.MISC, silverIngot, 0.7F, 100)
                .unlockedBy("has_raw_silver", has(rawSilver))
                .save(output, MinecraftRedux.id("silver_ingot_from_blasting_raw_silver"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ReduxItems.SILVER_SWORD.get())
                .pattern("S").pattern("I")
                .define('S', silverIngot).define('I', Items.IRON_SWORD)
                .unlockedBy("has_silver_ingot", has(silverIngot))
                .save(output, MinecraftRedux.id("silver_sword"));

        var alligatorScute = ReduxItems.ALLIGATOR_SCUTE.get();
        var paddedShieldTemplate = ReduxItems.PADDED_SHIELD_TEMPLATE.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, paddedShieldTemplate)
                .pattern("S").pattern("L")
                .define('S', alligatorScute).define('L', Items.LEATHER)
                .unlockedBy("has_alligator_scute", has(alligatorScute))
                .save(output, MinecraftRedux.id("padded_shield_template"));
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(paddedShieldTemplate), Ingredient.of(Items.SHIELD),
                        Ingredient.of(com.haugen.redux.content.steel.SteelContent.INGOT), RecipeCategory.COMBAT,
                        ReduxItems.PADDED_SHIELD.get())
                .unlocks("has_padded_shield_template", has(paddedShieldTemplate))
                .save(output, MinecraftRedux.id("padded_shield"));

        var dogwhistle = ReduxItems.DOGWHISTLE.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ReduxItems.DEPTHMETER.get())
                .pattern(" C ").pattern("CRC").pattern(" C ")
                .define('C', Items.COPPER_INGOT).define('R', Items.REDSTONE)
                .unlockedBy("has_redstone", has(Items.REDSTONE)).save(output, MinecraftRedux.id("depthmeter"));
        var steelIngot = com.haugen.redux.content.steel.SteelContent.INGOT;
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, dogwhistle)
                .pattern("CS")
                .define('C', Items.COPPER_INGOT).define('S', steelIngot)
                .unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT))
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(output, MinecraftRedux.id("dogwhistle"));

        var cloth = ReduxItems.CLOTH.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ReduxItems.GLIDER.get())
                .pattern("CCC").pattern("SIS").pattern(" S ")
                .define('C', cloth).define('S', Items.STICK).define('I', Items.COPPER_INGOT)
                .unlockedBy("has_cloth", has(cloth)).save(output, MinecraftRedux.id("glider"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, cloth)
                .requires(Items.STRING).requires(Items.STRING).requires(Items.STRING).requires(Items.STRING)
                .unlockedBy("has_string", has(Items.STRING))
                .save(output, MinecraftRedux.id("cloth"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.WHITE_BED)
                .pattern("## ").pattern("PPP")
                .define('#', cloth).define('P', Ingredient.of(ItemTags.PLANKS))
                .group("bed")
                .unlockedBy("has_cloth", has(cloth))
                .save(output, ResourceLocation.withDefaultNamespace("white_bed"));
        for (var color : DyeColor.values()) {
            if (color == DyeColor.WHITE) continue;
            String name = color.getName();
            var bed = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(name + "_bed"));
            var dye = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(name + "_dye"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, bed)
                    .requires(Items.WHITE_BED).requires(dye)
                    .group("bed")
                    .unlockedBy("has_white_bed", has(Items.WHITE_BED))
                    .save(output, ResourceLocation.withDefaultNamespace(name + "_bed"));
        }

        var basaltIron = com.haugen.redux.content.biome.ThemedBlocks.SMOOTH_BASALT_IRON_ORE;
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(basaltIron), RecipeCategory.MISC, Items.IRON_INGOT, 0.7F, 200)
                .unlockedBy("has_basalt_iron_ore", has(basaltIron))
                .save(output, MinecraftRedux.id("iron_ingot_from_smelting_basalt_iron_ore"));
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(basaltIron), RecipeCategory.MISC, Items.IRON_INGOT, 0.7F, 100)
                .unlockedBy("has_basalt_iron_ore", has(basaltIron))
                .save(output, MinecraftRedux.id("iron_ingot_from_blasting_basalt_iron_ore"));
        var steel = com.haugen.redux.content.steel.SteelContent.INGOT;
        var nugget = com.haugen.redux.content.steel.SteelContent.NUGGET;
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, com.haugen.redux.content.steel.SteelContent.SCYTHE)
                .pattern("III").pattern("  S").pattern(" S ")
                .define('I', steel).define('S', Items.STICK)
                .unlockedBy("has_steel_ingot", has(steel)).save(output, MinecraftRedux.id("scythe"));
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
        for (var set : WoodContent.sets()) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, set.planks(), 4)
                    .requires(set.log()).group("planks")
                    .unlockedBy("has_" + set.name() + "_log", has(set.log()))
                    .save(output, MinecraftRedux.id(set.name() + "_planks"));
            generateRecipes(output, MaterialFamilies.wood(set), net.minecraft.world.flag.FeatureFlags.VANILLA_SET);
            // These items have no uploaded material textures, so use vanilla oak outputs.
            ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, set.fallbacks().boat())
                    .pattern("# #").pattern("###").define('#', set.planks())
                    .unlockedBy("has_planks", has(set.planks())).group("oak_boat")
                    .save(output, MinecraftRedux.id("oak_boat_from_" + set.name()));
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, set.fallbacks().sign(), 3)
                    .pattern("###").pattern("###").pattern(" S ").define('#', set.planks()).define('S', Items.STICK)
                    .unlockedBy("has_planks", has(set.planks())).group("oak_sign")
                    .save(output, MinecraftRedux.id("oak_sign_from_" + set.name()));
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, set.fallbacks().hangingSign(), 6)
                    .pattern("C C").pattern("###").pattern("###").define('C', Items.CHAIN).define('#', set.log())
                    .unlockedBy("has_log", has(set.log())).group("oak_hanging_sign")
                    .save(output, MinecraftRedux.id("oak_hanging_sign_from_" + set.name()));
        }
        for (var set : StoneContent.sets()) {
            generateRecipes(output, MaterialFamilies.stone(set), net.minecraft.world.flag.FeatureFlags.VANILLA_SET);
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, set.stairs(), set.base(), 1);
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, set.slab(), set.base(), 2);
            stonecutting(output, RecipeCategory.DECORATIONS, set.wall(), set.base(), 1);
        }
        masonryRecipes(output);
        var paleMoss = com.haugen.redux.content.drop.DropBlocks.PALE_MOSS;
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Blocks.LODESTONE)
                .pattern("###").pattern("#I#").pattern("###").define('#', Blocks.CHISELED_STONE_BRICKS)
                .define('I', Items.IRON_INGOT).unlockedBy("has_chiseled_stone_bricks", has(Blocks.CHISELED_STONE_BRICKS))
                .save(output, ResourceLocation.withDefaultNamespace("lodestone"));
        var resin = com.haugen.redux.content.drop.DropBlocks.RESIN_CLUMP;
        var resinBlock = com.haugen.redux.content.drop.DropBlocks.RESIN_BLOCK;
        nineBlockStorageRecipes(output, RecipeCategory.DECORATIONS, resin, RecipeCategory.BUILDING_BLOCKS, resinBlock);
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, com.haugen.redux.content.drop.DropBlocks.CREAKING_HEART)
                .pattern("L").pattern("R").pattern("L").define('L', WoodContent.PALE_OAK.log()).define('R', resinBlock)
                .unlockedBy("has_resin_block", has(resinBlock)).save(output, MinecraftRedux.id("creaking_heart"));
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, com.haugen.redux.content.drop.DropBlocks.STRAW_BED, 4)
                .pattern("###").define('#', Blocks.HAY_BLOCK).unlockedBy("has_hay", has(Blocks.HAY_BLOCK))
                .save(output, MinecraftRedux.id("straw_bed"));
        var dryGrass = com.haugen.redux.content.drop.DropBlocks.SHORT_DRY_GRASS;
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, com.haugen.redux.content.drop.DropBlocks.THATCH)
                .pattern("##").pattern("##").define('#', dryGrass)
                .unlockedBy("has_dry_grass", has(dryGrass)).save(output, MinecraftRedux.id("thatch"));
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, com.haugen.redux.content.drop.DropBlocks.PALE_MOSS_CARPET, 3)
                .pattern("##").define('#', paleMoss).unlockedBy("has_pale_moss", has(paleMoss))
                .save(output, MinecraftRedux.id("pale_moss_carpet"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, com.haugen.redux.content.drop.DropBlocks.POTENT_SULFUR)
                .pattern("###").pattern("###").pattern("###").define('#', StoneContent.SULFUR.base())
                .unlockedBy("has_sulfur", has(StoneContent.SULFUR.base())).save(output, MinecraftRedux.id("potent_sulfur"));
        var spike = com.haugen.redux.content.drop.DropBlocks.SULFUR_SPIKE;
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, StoneContent.SULFUR.base())
                .pattern("##").pattern("##").define('#', spike)
                .unlockedBy("has_sulfur_spike", has(spike)).save(output, MinecraftRedux.id("sulfur_from_spikes"));

        hangingSign(output, Items.OAK_HANGING_SIGN, Blocks.OAK_LOG);
        hangingSign(output, Items.SPRUCE_HANGING_SIGN, Blocks.SPRUCE_LOG);
        hangingSign(output, Items.BIRCH_HANGING_SIGN, Blocks.BIRCH_LOG);
        hangingSign(output, Items.MANGROVE_HANGING_SIGN, Blocks.MANGROVE_LOG);
        hangingSign(output, Items.CHERRY_HANGING_SIGN, Blocks.CHERRY_LOG);
        hangingSign(output, Items.CRIMSON_HANGING_SIGN, Blocks.CRIMSON_STEM);
        hangingSign(output, Items.WARPED_HANGING_SIGN, Blocks.WARPED_STEM);
        hangingSign(output, Items.BAMBOO_HANGING_SIGN, Blocks.BAMBOO_BLOCK);
    }

    private static void masonryRecipes(RecipeOutput output) {
        for (var pair : List.of(new com.haugen.redux.content.stone.StoneSet[]{StoneContent.MARBLE, StoneContent.MARBLE_BRICKS},
                new com.haugen.redux.content.stone.StoneSet[]{StoneContent.LIMESTONE, StoneContent.LIMESTONE_BRICKS},
                new com.haugen.redux.content.stone.StoneSet[]{StoneContent.CINNABAR, StoneContent.CINNABAR_BRICKS},
                new com.haugen.redux.content.stone.StoneSet[]{StoneContent.SULFUR, StoneContent.SULFUR_BRICKS})) {
            ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, pair[1].base(), 4)
                    .pattern("##").pattern("##").define('#', pair[0].base())
                    .unlockedBy("has_stone", has(pair[0].base())).save(output, BuiltInRegistries.BLOCK.getKey(pair[1].base()));
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, pair[1].base(), pair[0].base(), 1);
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, pair[1].stairs(), pair[0].base(), 1);
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, pair[1].slab(), pair[0].base(), 2);
            stonecutting(output, RecipeCategory.DECORATIONS, pair[1].wall(), pair[0].base(), 1);
        }
        // Spring limestone already occurs naturally; cutting it exposes the ordinary building stone.
        stonecutting(output, RecipeCategory.BUILDING_BLOCKS, StoneContent.COBBLED_LIMESTONE.base(), StoneContent.LIMESTONE.base(), 1);
        for (var decoration : List.of(StoneContent.MARBLE_PILLAR, StoneContent.MARBLE_CAPSTONE))
            stonecutting(output, RecipeCategory.BUILDING_BLOCKS, decoration, StoneContent.MARBLE.base(), 1);
        stonecutting(output, RecipeCategory.BUILDING_BLOCKS, StoneContent.CARVED_LIMESTONE, StoneContent.LIMESTONE.base(), 1);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, StoneContent.MARBLE_PILLAR, 2)
                .pattern("#").pattern("#").define('#', StoneContent.MARBLE.base())
                .unlockedBy("has_marble", has(StoneContent.MARBLE.base())).save(output, MinecraftRedux.id("marble_pillar"));
        for (var pair : List.of(new Block[]{StoneContent.MARBLE.slab(), StoneContent.MARBLE_CAPSTONE},
                new Block[]{StoneContent.LIMESTONE_BRICKS.slab(), StoneContent.CARVED_LIMESTONE})) {
            ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, pair[1])
                    .pattern("#").pattern("#").define('#', pair[0]).unlockedBy("has_slab", has(pair[0]))
                    .save(output, BuiltInRegistries.BLOCK.getKey(pair[1]));
        }
    }

    @Override
    protected ResourceLocation getRecipeIdentifier(ResourceLocation identifier) {
        // Keep explicit vanilla override IDs; Redux recipes already use MinecraftRedux.id.
        return identifier;
    }
}
