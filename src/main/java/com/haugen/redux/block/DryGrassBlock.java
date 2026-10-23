package com.haugen.redux.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Single-block grass that also survives on dry sand and terracotta. */
public final class DryGrassBlock extends BushBlock {
    public static final MapCodec<DryGrassBlock> CODEC = simpleCodec(DryGrassBlock::new);
    public DryGrassBlock(Properties properties) { super(properties); }
    @Override public MapCodec<DryGrassBlock> codec() { return CODEC; }
    @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)
                || state.is(Blocks.TERRACOTTA) || state.is(Blocks.YELLOW_TERRACOTTA) || state.is(Blocks.COARSE_DIRT);
    }
}
