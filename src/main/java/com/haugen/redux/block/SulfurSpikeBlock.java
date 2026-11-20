package com.haugen.redux.block;

import com.haugen.redux.content.stone.StoneContent;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

public final class SulfurSpikeBlock extends PointedDripstoneBlock {
    private static final MapCodec<PointedDripstoneBlock> CODEC = simpleCodec(SulfurSpikeBlock::new);
    public static final DirectionProperty DIRECTION = PointedDripstoneBlock.TIP_DIRECTION;
    public static final EnumProperty<DripstoneThickness> THICKNESS = PointedDripstoneBlock.THICKNESS;

    public SulfurSpikeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<PointedDripstoneBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction direction = context.getNearestLookingVerticalDirection().getOpposite();
        if (!canAttach(level, pos, direction)) direction = direction.getOpposite();
        if (!canAttach(level, pos, direction)) return null;
        return spikeState(level, pos, direction, !context.isSecondaryUseActive());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canAttach(level, pos, state.getValue(DIRECTION));
    }

    private boolean canAttach(LevelReader level, BlockPos pos, Direction direction) {
        BlockPos support = pos.relative(direction.getOpposite());
        BlockState state = level.getBlockState(support);
        return points(state, direction) || state.isFaceSturdy(level, support, direction);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction changedSide, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (!changedSide.getAxis().isVertical()) return state;
        Direction direction = state.getValue(DIRECTION);
        if (!canAttach(level, pos, direction)) {
            level.scheduleTick(pos, this, direction == Direction.DOWN ? 2 : 1);
            return state;
        }
        return state.setValue(THICKNESS, thickness(level, pos, direction,
                state.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE));
    }

    private BlockState spikeState(LevelReader level, BlockPos pos, Direction direction, boolean merge) {
        return defaultBlockState().setValue(DIRECTION, direction)
                .setValue(THICKNESS, thickness(level, pos, direction, merge))
                .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
    }

    private DripstoneThickness thickness(LevelReader level, BlockPos pos, Direction direction, boolean merge) {
        BlockState ahead = level.getBlockState(pos.relative(direction));
        if (points(ahead, direction.getOpposite())) {
            return merge || ahead.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE
                    ? DripstoneThickness.TIP_MERGE : DripstoneThickness.TIP;
        }
        if (!points(ahead, direction)) return DripstoneThickness.TIP;
        var nextThickness = ahead.getValue(THICKNESS);
        if (nextThickness == DripstoneThickness.TIP || nextThickness == DripstoneThickness.TIP_MERGE) {
            return DripstoneThickness.FRUSTUM;
        }
        return points(level.getBlockState(pos.relative(direction.getOpposite())), direction)
                ? DripstoneThickness.MIDDLE : DripstoneThickness.BASE;
    }

    private boolean points(BlockState state, Direction direction) {
        return state.is(this) && state.getValue(DIRECTION) == direction;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.canSurvive(level, pos)) return;
        if (state.getValue(DIRECTION) == Direction.DOWN) {
            var falling = FallingBlockEntity.fall(level, pos, state);
            falling.setHurtsEntities(2, 20);
        } else {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(DIRECTION) != Direction.DOWN || !level.getBlockState(pos.above()).is(StoneContent.SULFUR.base())
                || random.nextInt(32) != 0) return;
        for (int depth = 1; depth < 6; depth++) {
            BlockPos tip = pos.below(depth);
            var current = level.getBlockState(tip);
            if (current.isAir()) {
                level.setBlockAndUpdate(tip, spikeState(level, tip, Direction.DOWN, true));
                return;
            }
            if (!current.is(this) || current.getValue(DIRECTION) != Direction.DOWN) return;
        }
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide && projectile instanceof ThrownTrident && projectile.getDeltaMovement().lengthSqr() > 0.36
                && projectile.mayInteract(level, hit.getBlockPos())) level.destroyBlock(hit.getBlockPos(), true);
    }

}
