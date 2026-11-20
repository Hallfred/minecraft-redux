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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SulfurSpikeBlock extends Block {
    private static final MapCodec<SulfurSpikeBlock> CODEC = simpleCodec(SulfurSpikeBlock::new);
    private static final VoxelShape SHAPE = box(5, 0, 5, 11, 16, 11);
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty DIRECTION = PointedDripstoneBlock.TIP_DIRECTION;

    public SulfurSpikeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DIRECTION, Direction.UP));
    }

    @Override
    protected MapCodec<SulfurSpikeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DIRECTION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction preferred = context.getNearestLookingVerticalDirection().getOpposite();
        var state = defaultBlockState().setValue(DIRECTION, preferred);
        if (state.canSurvive(context.getLevel(), context.getClickedPos())) return state;
        state = state.setValue(DIRECTION, preferred.getOpposite());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction tip = state.getValue(DIRECTION);
        BlockPos support = pos.relative(tip.getOpposite());
        var block = level.getBlockState(support);
        return block.is(this) ? block.getValue(DIRECTION) == tip : block.isFaceSturdy(level, support, tip);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(DIRECTION).getOpposite() && !state.canSurvive(level, pos)) {
            level.scheduleTick(pos, this, 1);
        }
        return state;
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
                level.setBlockAndUpdate(tip, state);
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

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
