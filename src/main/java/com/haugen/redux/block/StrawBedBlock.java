package com.haugen.redux.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

public final class StrawBedBlock extends BedBlock {
    private static final VoxelShape MATTRESS = box(0, 0, 0, 16, 4, 16);

    public StrawBedBlock(Properties properties) {
        super(DyeColor.YELLOW, properties);
    }

    @Override
    public MapCodec<BedBlock> codec() {
        return simpleCodec(StrawBedBlock::new);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(PART) == BedPart.FOOT) return MATTRESS;
        VoxelShape pillow = switch (state.getValue(FACING)) {
            case NORTH -> box(0, 4, 0, 16, 5, 8);
            case SOUTH -> box(0, 4, 8, 16, 5, 16);
            case EAST -> box(8, 4, 0, 16, 5, 16);
            case WEST -> box(0, 4, 0, 8, 5, 16);
            default -> Shapes.empty();
        };
        return Shapes.or(MATTRESS, pillow);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (BedBlock.canSetSpawn(level)) return super.useWithoutItem(state, level, pos, player, hit);
        if (!level.isClientSide) level.destroyBlock(pos, false);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
