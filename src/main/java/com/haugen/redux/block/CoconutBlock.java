package com.haugen.redux.block;

import com.haugen.redux.registry.ReduxBlocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Palm-trunk fruit. Keeps the original coconut ID, age and facing properties.
 */
public final class CoconutBlock extends ModCocoaBlock {
    public static final MapCodec<CocoaBlock> CODEC = simpleCodec(CoconutBlock::new);

    public CoconutBlock(Properties properties) {
        super(ReduxBlocks.COCOA_LOGS, properties);
    }

    @Override
    public MapCodec<CocoaBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState().setValue(FACING, direction);
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) return state;
            }
        }
        return null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int size = 4 + state.getValue(AGE) * 2;
        double low = 8 - size / 2.0, high = 8 + size / 2.0;
        return switch (state.getValue(FACING)) {
            case NORTH -> box(low, 12 - size, 0, high, 12, size);
            case SOUTH -> box(low, 12 - size, 16 - size, high, 12, 16);
            case WEST -> box(0, 12 - size, low, size, 12, high);
            default -> box(16 - size, 12 - size, low, 16, 12, high);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < 2) return InteractionResult.PASS;
        if (!level.isClientSide) {
            popResource(level, pos, new ItemStack(asItem(), 1 + level.random.nextInt(3)));
            level.setBlock(pos, state.setValue(AGE, 0), 3);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
