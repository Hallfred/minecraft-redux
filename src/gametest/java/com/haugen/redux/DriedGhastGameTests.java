package com.haugen.redux;

import com.haugen.redux.block.DriedGhastBlock;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.worldgen.DriedGhastGeneration;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;

public class DriedGhastGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 80)
    public void waterloggingKeepsDecorativeBlock(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var block = ReduxBlocks.DRIED_GHAST;
        var level = helper.getLevel();
        level.setBlock(pos, block.defaultBlockState(), 3);
        helper.assertTrue(block.placeLiquid(level, pos, level.getBlockState(pos), Fluids.WATER.getSource(false)), "Dried Ghast must accept water");
        level.scheduleTick(pos, block, 1);
        helper.runAfterDelay(20, () -> {
            var state = level.getBlockState(pos);
            helper.assertTrue(state.is(block) && state.getValue(DriedGhastBlock.WATERLOGGED), "Waterlogging must preserve the block without transformation");
            helper.assertTrue(state.getFluidState().isSource(), "Waterlogged block must contain source water");
            var bucket = block.pickupBlock(null, level, pos, state);
            helper.assertTrue(bucket.is(Items.WATER_BUCKET), "Water must be removable with a bucket");
            helper.assertTrue(level.getBlockState(pos).is(block) && !level.getBlockState(pos).getValue(DriedGhastBlock.WATERLOGGED), "Removing water must preserve the dry block");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fossilGenerationIsStableAndRespectsBounds(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        BoundingBox chunk = new BoundingBox(pos);
        BoundingBox chosen = null;
        // Vary the fossil center while keeping its sole candidate at the same test position.
        for (int height = 0; height < 128 && chosen == null; height++) {
            BoundingBox fossil = new BoundingBox(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY() + height, pos.getZ());
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            if (DriedGhastGeneration.place(level, fossil, chunk)) chosen = fossil;
        }
        helper.assertTrue(chosen != null, "Fossil generation must be capable of placing a Dried Ghast");
        var generatedState = level.getBlockState(pos);
        helper.assertTrue(generatedState.is(ReduxBlocks.DRIED_GHAST), "Fossils must place the registered block");
        level.setBlock(pos, Blocks.BONE_BLOCK.defaultBlockState(), 3);
        helper.assertTrue(!DriedGhastGeneration.place(level, chosen, chunk), "Generation must not overwrite fossil blocks");
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        helper.assertTrue(!DriedGhastGeneration.place(level, chosen, new BoundingBox(pos.above())), "Generation must stay within the active chunk bounds");
        helper.assertTrue(DriedGhastGeneration.place(level, chosen, chunk) && level.getBlockState(pos).equals(generatedState), "Repeat generation must select the same position and rotation");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void breakingDropsDriedGhast(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlock(pos, ReduxBlocks.DRIED_GHAST.defaultBlockState(), 3);
        var drops = net.minecraft.world.level.block.Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ReduxBlocks.DRIED_GHAST_ITEM), "Breaking the block must drop its block item");
        helper.succeed();
    }
}
