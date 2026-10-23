package com.haugen.redux;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ConcreteRemovalGameTests implements FabricGameTest {
    private static List<Block> concreteBlocks() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            return id.getNamespace().equals("minecraft")
                    && (id.getPath().endsWith("_concrete") || id.getPath().endsWith("_concrete_powder"));
        }).toList();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void allColorsHaveNoRecipesOrDropsAndHaveWorldgenReplacements(GameTestHelper helper) {
        var blocks = concreteBlocks();
        var policy = ReduxContentRemovalPolicy.INSTANCE;
        helper.assertTrue(blocks.size() == 32, "All 16 colors of concrete and powder must be covered");
        for (var block : blocks) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            helper.assertTrue(policy.removesBlock(block) && policy.removesItem(new ItemStack(block)),
                    "Concrete remains usable: " + id);
            helper.assertTrue(Block.getDrops(block.defaultBlockState(), helper.getLevel(),
                    helper.absolutePos(new BlockPos(2, 1, 2)), null).isEmpty(), "Concrete still drops items: " + id);
            var replacement = ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(block.defaultBlockState());
            helper.assertTrue(replacement.is(block instanceof ConcretePowderBlock ? Blocks.SAND : Blocks.STONE),
                    "Unprocessed concrete markers must not remain in generated structures: " + id);
        }
        for (var holder : helper.getLevel().getRecipeManager().getRecipes()) {
            var result = holder.value().getResultItem(helper.getLevel().registryAccess());
            helper.assertTrue(blocks.stream().noneMatch(block -> result.is(block.asItem())),
                    "A recipe still produces concrete or powder: " + holder.id());
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void powderCannotHardenOnPlacementWaterContactOrLanding(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(pos.east(), Blocks.WATER.defaultBlockState(), 2);
        for (var block : concreteBlocks()) {
            if (!(block instanceof ConcretePowderBlock powder)) continue;
            var stack = new ItemStack(powder);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            var placement = powder.getStateForPlacement(context);
            helper.assertTrue(placement != null && placement.is(powder),
                    "Placement in water must not produce removed concrete: " + powder);

            var state = powder.defaultBlockState();
            level.setBlock(pos, state, 2);
            var updated = state.updateShape(Direction.EAST, Blocks.WATER.defaultBlockState(), level, pos, pos.east());
            helper.assertTrue(updated.is(powder), "Neighboring water must not produce removed concrete: " + powder);

            powder.onLand(level, pos, state, Blocks.WATER.defaultBlockState(), null);
            helper.assertTrue(level.getBlockState(pos).is(powder),
                    "Falling powder must not produce removed concrete when landing in water: " + powder);
        }
        helper.succeed();
    }
}
