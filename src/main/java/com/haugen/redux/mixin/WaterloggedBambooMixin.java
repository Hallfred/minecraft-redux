package com.haugen.redux.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla bamboo keeps its item, models, collision and growth rules while holding source water. */
@Mixin(BambooStalkBlock.class)
abstract class WaterloggedBambooMixin extends Block implements SimpleWaterloggedBlock {
    WaterloggedBambooMixin(Properties properties) { super(properties); }
    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void redux$waterProperty(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(BlockStateProperties.WATERLOGGED);
    }
    @Inject(method = "<init>", at = @At("TAIL"))
    private void redux$dryDefault(Properties properties, CallbackInfo ci) {
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
    }
    @Override protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
    @Inject(method = "updateShape", at = @At("HEAD"))
    private void redux$flow(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos, CallbackInfoReturnable<BlockState> cir) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
    }
    @Inject(method = "getStateForPlacement", at = @At("HEAD"), cancellable = true)
    private void redux$plantInWater(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        var level = context.getLevel(); var pos = context.getClickedPos();
        if (level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos.below()).is(BlockTags.BAMBOO_PLANTABLE_ON))
            cir.setReturnValue(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true).setValue(BambooStalkBlock.AGE, 1));
    }
    @Unique private static boolean redux$growThroughWater(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getValue(BlockStateProperties.WATERLOGGED) || !level.getBlockState(pos.above()).is(Blocks.WATER)) return false;
        int height = 1;
        while (height < 16 && level.getBlockState(pos.below(height)).is(Blocks.BAMBOO)) height++;
        if (height >= 16) return false;
        level.setBlock(pos.above(), Blocks.BAMBOO.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)
                .setValue(BambooStalkBlock.AGE, state.getValue(BambooStalkBlock.AGE)), Block.UPDATE_ALL);
        return true;
    }
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void redux$underwaterGrowth(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (state.getValue(BlockStateProperties.WATERLOGGED) && level.getBlockState(pos.above()).is(Blocks.WATER)) {
            if (state.getValue(BambooStalkBlock.STAGE) == 0 && random.nextInt(3) == 0 && level.getRawBrightness(pos.above(), 0) >= 9)
                redux$growThroughWater(level, pos, state);
            ci.cancel();
        }
    }
    @Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
    private void redux$fertilizeWater(LevelReader level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        pos = redux$top(level, pos);
        state = level.getBlockState(pos);
        if (state.getValue(BlockStateProperties.WATERLOGGED) && level.getBlockState(pos.above()).is(Blocks.WATER)) {
            int height = 1;
            while (height < 16 && level.getBlockState(pos.below(height)).is(Blocks.BAMBOO)) height++;
            cir.setReturnValue(height < 16);
        }
    }
    @Inject(method = "performBonemeal", at = @At("HEAD"), cancellable = true)
    private void redux$bonemealWater(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, CallbackInfo ci) {
        pos = redux$top(level, pos);
        state = level.getBlockState(pos);
        if (state.getValue(BlockStateProperties.WATERLOGGED) && level.getBlockState(pos.above()).is(Blocks.WATER)) {
            int growth = 1 + random.nextInt(3);
            for (int i = 0; i < growth && redux$growThroughWater(level, pos, state); i++) pos = pos.above();
            ci.cancel();
        }
    }
    @Unique private static BlockPos redux$top(BlockGetter level, BlockPos pos) {
        for (int i = 0; i < 16 && level.getBlockState(pos.above()).is(Blocks.BAMBOO); i++) pos = pos.above();
        return pos;
    }
}
