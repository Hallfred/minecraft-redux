package com.haugen.redux;

import com.haugen.redux.block.PricklyPearBlock;
import com.haugen.redux.content.plant.ReduxPlants;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class PricklyPearGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void placementFollowsPlayerAndSupportsStructureTransforms(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ReduxPlants.PRICKLY_PEAR));
        var sand = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(sand, Blocks.SAND.defaultBlockState(), 3);
        for (var direction : Direction.Plane.HORIZONTAL) {
            player.setYRot(direction.toYRot());
            var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                    player.getMainHandItem(), new BlockHitResult(Vec3.atCenterOf(sand), Direction.UP, sand, false));
            var state = ReduxPlants.PRICKLY_PEAR.getStateForPlacement(context);
            helper.assertTrue(state.getValue(PricklyPearBlock.FACING) == direction.getOpposite(),
                    "Prickly pear placement must face the player from all four directions");
            helper.assertTrue(state.rotate(Rotation.CLOCKWISE_180).getValue(PricklyPearBlock.FACING) == direction,
                    "Structure rotation must rotate prickly pears");
            helper.assertTrue(state.mirror(Mirror.FRONT_BACK).mirror(Mirror.FRONT_BACK).equals(state),
                    "Mirroring twice must restore the entire plant state");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void growthAndHarvestKeepPlantOrientation(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlock(pos.below(), Blocks.SAND.defaultBlockState(), 3);
        var plant = (PricklyPearBlock) ReduxPlants.PRICKLY_PEAR;
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (var direction : Direction.Plane.HORIZONTAL) {
            for (int variant = 0; variant < 2; variant++) {
                var initial = plant.defaultBlockState().setValue(PricklyPearBlock.FACING, direction)
                        .setValue(PricklyPearBlock.VARIANT, variant);
                level.setBlock(pos, initial, 3);
                for (int age = 1; age <= 3; age++) {
                    plant.performBonemeal(level, level.random, pos, level.getBlockState(pos));
                    helper.assertTrue(level.getBlockState(pos).equals(initial.setValue(PricklyPearBlock.AGE, age)),
                            "Growth must preserve facing and model variant");
                }
                level.getBlockState(pos).useWithoutItem(level, player,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                helper.assertTrue(level.getBlockState(pos).equals(initial.setValue(PricklyPearBlock.AGE, 1)),
                        "Harvest must reset growth without changing facing or model variant");
            }
        }
        helper.succeed();
    }
}
