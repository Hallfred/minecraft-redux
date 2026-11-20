package com.haugen.redux;

import com.haugen.redux.block.CreakingHeartBlock;
import com.haugen.redux.block.ShelfMushroomBlock;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import com.haugen.redux.content.wood.WoodContent;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class DropIntegrationGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void heartPowersOnlyBetweenAlignedPaleOakLogs(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var log = WoodContent.PALE_OAK.log().defaultBlockState();
        level.setBlockAndUpdate(pos.below(), log);
        level.setBlockAndUpdate(pos.above(), log);
        level.setBlockAndUpdate(pos, DropBlocks.CREAKING_HEART.defaultBlockState());
        helper.runAfterDelay(24, () -> {
            helper.assertTrue(level.getBlockState(pos).getValue(CreakingHeartBlock.ACTIVE),
                    "Aligned pale oak logs must activate the heart");
            level.setBlockAndUpdate(pos.above(), Blocks.OAK_LOG.defaultBlockState());
        });
        helper.runAfterDelay(48, () -> {
            helper.assertFalse(level.getBlockState(pos).getValue(CreakingHeartBlock.ACTIVE),
                    "Ordinary oak logs must not activate the heart");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sulfurCubeAbsorptionAndBucketPreserveTheBlock(GameTestHelper helper) {
        var level = helper.getLevel();
        var cube = helper.spawn(DropMobs.SULFUR_CUBE, new BlockPos(2, 2, 2));
        cube.setSize(2, true);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_ICE, 2));
        cube.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(cube.absorbed().is(Items.BLUE_ICE) && cube.isNoAi()
                        && player.getMainHandItem().getCount() == 1, "Feeding the cube must consume one block");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        cube.interact(player, InteractionHand.MAIN_HAND);
        var bucket = player.getMainHandItem();
        helper.assertTrue(bucket.is(DropMobs.SULFUR_CUBE_BUCKET) && bucket.has(DataComponents.BUCKET_ENTITY_DATA)
                && cube.isRemoved(), "Capturing the cube must preserve its data and remove the original");

        var support = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atCenterOf(support), Direction.UP, support, false);
        var result = bucket.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result.consumesAction(), "The filled bucket must release onto an open surface");
        var released = level.getEntities(DropMobs.SULFUR_CUBE, new net.minecraft.world.phys.AABB(support).inflate(2),
                mob -> mob.isAlive()).getFirst();
        helper.assertTrue(released.absorbed().is(Items.BLUE_ICE) && released.isNoAi()
                        && player.getMainHandItem().is(Items.BUCKET),
                "The released cube must keep its block and return an empty bucket");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shelfMushroomDropsItsStack(GameTestHelper helper) {
        var state = DropBlocks.SHELF_MUSHROOM.defaultBlockState().setValue(ShelfMushroomBlock.AMOUNT, 3);
        var drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)),
                null, null, ItemStack.EMPTY);
        int mushrooms = drops.stream().filter(stack -> stack.is(DropBlocks.SHELF_MUSHROOM.asItem()))
                .mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(mushrooms == 3, "Three shelves must drop three mushrooms");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void farmVariantsPersistAndColoredEggsCraft(GameTestHelper helper) {
        var level = helper.getLevel();
        var chicken = EntityType.CHICKEN.create(level);
        FarmAnimalVariant.set(chicken, FarmAnimalVariant.COLD);
        var tag = new CompoundTag();
        chicken.addAdditionalSaveData(tag);
        var loaded = EntityType.CHICKEN.create(level);
        loaded.readAdditionalSaveData(tag);
        helper.assertTrue(FarmAnimalVariant.of(loaded) == FarmAnimalVariant.COLD
                        && FarmAnimalVariant.of(loaded).egg() == DropMobs.BLUE_EGG,
                "Saved cold chickens must keep their variant and egg type");
        for (var egg : List.of(Items.EGG, DropMobs.BLUE_EGG, DropMobs.BROWN_EGG)) {
            var input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.PUMPKIN), new ItemStack(Items.SUGAR),
                    new ItemStack(egg)));
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input, level.registryAccess()).is(Items.PUMPKIN_PIE),
                    "Pumpkin pie must accept each chicken egg");
        }
        helper.succeed();
    }
}
