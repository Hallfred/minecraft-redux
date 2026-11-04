package com.haugen.redux;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.content.wood.WoodSet;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Arrays;
import java.util.List;

public class BlocksetGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void woodFamiliesCraftTheirOwnTexturedBlocks(GameTestHelper helper) {
        for (var set : WoodContent.sets()) {
            var plank = set.planks();
            assertCraft(helper, plank, 4, 1, 1, set.log());
            assertCraft(helper, set.shapes().get(WoodSet.Shape.STAIRS), 4, 3, 3,
                    plank, null, null, plank, plank, null, plank, plank, plank);
            assertCraft(helper, set.shapes().get(WoodSet.Shape.SLAB), 6, 3, 1, plank, plank, plank);
            assertCraft(helper, set.shapes().get(WoodSet.Shape.DOOR), 3, 2, 3, plank, plank, plank, plank, plank, plank);
            assertCraft(helper, set.shapes().get(WoodSet.Shape.TRAPDOOR), 2, 3, 2, plank, plank, plank, plank, plank, plank);
            assertCraft(helper, set.shapes().get(WoodSet.Shape.FENCE), 3, 3, 2,
                    plank, Items.STICK, plank, plank, Items.STICK, plank);
            assertCraft(helper, set.shapes().get(WoodSet.Shape.FENCE_GATE), 1, 3, 2,
                    Items.STICK, plank, Items.STICK, Items.STICK, plank, Items.STICK);
            assertCraft(helper, set.shapes().get(WoodSet.Shape.BUTTON), 1, 1, 1, plank);
            assertCraft(helper, set.shapes().get(WoodSet.Shape.PRESSURE_PLATE), 1, 2, 1, plank, plank);
            assertCraft(helper, Items.STICK, 4, 1, 2, plank, plank);
            helper.assertTrue(set.shapes().get(WoodSet.Shape.STAIRS).defaultBlockState().is(BlockTags.WOODEN_STAIRS),
                    "Wood shapes must participate in vanilla material tags: " + set.name());
        }
        helper.assertTrue(WoodContent.CYPRESS_SET.log() == WoodContent.CYPRESS.log, "Cypress must keep its existing tree log");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void untexturedWoodItemsCraftAsOak(GameTestHelper helper) {
        for (var set : WoodContent.sets()) {
            var plank = set.planks();
            var log = set.log();
            assertCraft(helper, Items.OAK_BOAT, 1, 3, 2, plank, null, plank, plank, plank, plank);
            assertCraft(helper, Items.OAK_SIGN, 3, 3, 3,
                    plank, plank, plank, plank, plank, plank, null, Items.STICK, null);
            assertCraft(helper, Items.OAK_HANGING_SIGN, 6, 3, 3,
                    Items.CHAIN, null, Items.CHAIN, log, log, log, log, log, log);
            for (String suffix : List.of("boat", "chest_boat", "sign", "hanging_sign")) {
                helper.assertTrue(!BuiltInRegistries.ITEM.containsKey(MinecraftRedux.id(set.name() + "_" + suffix)),
                        "Untextured variants must not be registered: " + set.name() + "_" + suffix);
            }
        }
        assertCraft(helper, Items.OAK_CHEST_BOAT, 1, 2, 1, Items.OAK_BOAT, Items.CHEST);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void masonryIsAvailableThroughCraftingAndStonecutting(GameTestHelper helper) {
        for (var set : StoneContent.sets()) {
            assertStonecut(helper, set.base(), set.stairs(), 1);
            assertStonecut(helper, set.base(), set.slab(), 2);
            assertStonecut(helper, set.base(), set.wall(), 1);
            helper.assertTrue(set.wall().defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
                    "Masonry must be tagged for pickaxes: " + set.name());
        }
        var marble = StoneContent.MARBLE.base();
        var limestone = StoneContent.LIMESTONE.base();
        assertCraft(helper, StoneContent.MARBLE_BRICKS.base(), 4, 2, 2, marble, marble, marble, marble);
        assertCraft(helper, StoneContent.LIMESTONE_BRICKS.base(), 4, 2, 2, limestone, limestone, limestone, limestone);
        assertCraft(helper, StoneContent.MARBLE_PILLAR, 2, 1, 2, marble, marble);
        assertStonecut(helper, com.haugen.redux.content.biome.ThemedBlocks.SPRING_LIMESTONE, limestone, 1);
        assertStonecut(helper, limestone, StoneContent.COBBLED_LIMESTONE.base(), 1);
        assertStonecut(helper, marble, StoneContent.MARBLE_CAPSTONE, 1);
        assertStonecut(helper, limestone, StoneContent.CARVED_LIMESTONE, 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void doubleSlabsAndDoorsDropTheCorrectNumberOfItems(GameTestHelper helper) {
        for (var set : WoodContent.sets()) {
            var slab = set.shapes().get(WoodSet.Shape.SLAB);
            var door = set.shapes().get(WoodSet.Shape.DOOR);
            var doubleSlab = slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
            helper.assertTrue(dropCount(helper, doubleSlab) == 2, "Double wooden slabs must drop two items: " + set.name());
            helper.assertTrue(dropCount(helper, door.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)) == 1
                            && dropCount(helper, door.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER)) == 0,
                    "A two-block door must drop exactly one item: " + set.name());
        }
        for (var set : StoneContent.sets()) {
            helper.assertTrue(dropCount(helper, set.slab().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE)) == 2,
                    "Double stone slabs must drop two items: " + set.name());
        }
        helper.succeed();
    }

    private static int dropCount(GameTestHelper helper, net.minecraft.world.level.block.state.BlockState state) {
        return Block.getDrops(state, helper.getLevel(), BlockPos.ZERO, null, helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL),
                Items.DIAMOND_PICKAXE.getDefaultInstance()).stream().mapToInt(ItemStack::getCount).sum();
    }

    private static void assertCraft(GameTestHelper helper, ItemLike expected, int count, int width, int height, ItemLike... items) {
        var input = CraftingInput.of(width, height, Arrays.stream(items)
                .map(item -> item == null ? ItemStack.EMPTY : item.asItem().getDefaultInstance()).toList());
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).orElseThrow();
        var result = recipe.value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(result.is(expected.asItem()) && result.getCount() == count,
                "Unexpected craft for " + expected.asItem() + ": " + result);
    }

    private static void assertStonecut(GameTestHelper helper, Block inputBlock, Block expected, int count) {
        var input = new SingleRecipeInput(inputBlock.asItem().getDefaultInstance());
        var found = helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING).stream()
                .filter(recipe -> recipe.value().matches(input, helper.getLevel()))
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .anyMatch(result -> result.is(expected.asItem()) && result.getCount() == count);
        helper.assertTrue(found, "Missing stonecutting conversion: " + inputBlock + " -> " + expected);
    }
}
