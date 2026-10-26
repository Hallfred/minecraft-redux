package com.haugen.redux.content.biome;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Scheduled ticks update emitted light, including plants placed during daytime. */
public final class NocturnalPlants {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    /** Protochunk writes do not invoke onPlace; seed light and persist the first scheduled update explicitly. */
    public static void startWorldgenTicks(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(LIT)) return;
        level.setBlock(pos, state.setValue(LIT, level.getLevel().isNight()), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), 1);
    }

    private static void update(BlockState state, ServerLevel level, BlockPos pos) {
        boolean lit = level.isNight();
        if (state.getValue(LIT) != lit) level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), 100 + Math.floorMod(pos.hashCode(), 100));
    }

    public static class Moss extends Block {
        public Moss(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(LIT); }
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide) level.scheduleTick(pos, this, 1);
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { update(state, level, pos); }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { update(state, level, pos); }
    }

    public static class Fern extends DoublePlantBlock {
        public Fern(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }
        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide) level.scheduleTick(pos, this, 1);
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { update(state, level, pos); }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { update(state, level, pos); }
    }
}
