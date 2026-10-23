package com.haugen.redux.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;

/** A two-block shoreline plant whose lower half can occupy shallow water. */
public final class CattailBlock extends DoublePlantBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<CattailBlock> CODEC = simpleCodec(CattailBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public CattailBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }
    @Override public MapCodec<CattailBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder); builder.add(WATERLOGGED);
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) return super.canSurvive(state, level, pos);
        var soil = level.getBlockState(pos.below());
        if (!(soil.is(Blocks.MUD) || soil.is(Blocks.CLAY) || soil.is(Blocks.SAND) || super.mayPlaceOn(soil, level, pos.below()))) return false;
        if (!level.getFluidState(pos.above()).isEmpty()) return false;
        if (level.getFluidState(pos).is(FluidTags.WATER)) return true;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(pos.below().relative(dir)).is(FluidTags.WATER)) return true;
        }
        return false;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(FluidTags.WATER));
    }
    @Override protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        var result = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        return result.isAir() && state.getValue(WATERLOGGED) ? Fluids.WATER.defaultFluidState().createLegacyBlock() : result;
    }
}
