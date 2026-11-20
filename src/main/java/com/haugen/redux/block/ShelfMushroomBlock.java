package com.haugen.redux.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.Vec3;

public final class ShelfMushroomBlock extends HorizontalDirectionalBlock implements BonemealableBlock {
    public static final IntegerProperty STAGE = BlockStateProperties.AGE_1;
    private static final MapCodec<ShelfMushroomBlock> CODEC = simpleCodec(ShelfMushroomBlock::new);

    public ShelfMushroomBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(STAGE, 0));
    }

    @Override
    protected MapCodec<ShelfMushroomBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        for (Direction direction : context.getNearestLookingDirections()) {
            if (!direction.getAxis().isHorizontal()) continue;
            var state = defaultBlockState().setValue(FACING, direction.getOpposite());
            if (state.canSurvive(context.getLevel(), pos)) return state;
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos support = pos.relative(facing.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, facing);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int stage = state.getValue(STAGE);
        Direction facing = state.getValue(FACING);
        if (facing == Direction.NORTH) {
            return stage == 0 ? Shapes.or(box(3, 9, 9, 13, 11, 16), box(5, 8, 12, 11, 9, 16))
                    : Shapes.or(box(1, 8, 6, 15, 11, 16), box(4, 6, 10, 12, 8, 16));
        }
        return switch (facing) {
            case SOUTH -> Shapes.or(rotateShape(stage == 0
                    ? Shapes.or(box(3, 9, 9, 13, 11, 16), box(5, 8, 12, 11, 9, 16))
                    : Shapes.or(box(1, 8, 6, 15, 11, 16), box(4, 6, 10, 12, 8, 16)), 180));
            case EAST -> rotateShape(stage == 0
                    ? Shapes.or(box(3, 9, 9, 13, 11, 16), box(5, 8, 12, 11, 9, 16))
                    : Shapes.or(box(1, 8, 6, 15, 11, 16), box(4, 6, 10, 12, 8, 16)), 90);
            case WEST -> rotateShape(stage == 0
                    ? Shapes.or(box(3, 9, 9, 13, 11, 16), box(5, 8, 12, 11, 9, 16))
                    : Shapes.or(box(1, 8, 6, 15, 11, 16), box(4, 6, 10, 12, 8, 16)), 270);
            default -> Shapes.empty();
        };
    }

    private static VoxelShape rotateShape(VoxelShape shape, int degrees) {
        VoxelShape rotated = Shapes.empty();
        for (var box : shape.toAabbs()) {
            VoxelShape part = switch (degrees) {
                case 90 -> Shapes.box(1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX);
                case 180 -> Shapes.box(1 - box.maxX, box.minY, 1 - box.maxZ,
                        1 - box.minX, box.maxY, 1 - box.minZ);
                case 270 -> Shapes.box(box.minZ, box.minY, 1 - box.maxX,
                        box.maxZ, box.maxY, 1 - box.minX);
                default -> Shapes.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            };
            rotated = Shapes.or(rotated, part);
        }
        return rotated;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(STAGE) == 0;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_CLIENTS);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        super.fallOn(level, state, pos, entity, fallDistance * 0.5F);
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        if (entity.isSuppressingBounce()) {
            super.updateEntityAfterFallOn(level, entity);
            return;
        }
        Vec3 velocity = entity.getDeltaMovement();
        if (velocity.y < 0) {
            double bounce = entity instanceof LivingEntity ? 1.0 : 0.8;
            entity.setDeltaMovement(velocity.x, -velocity.y * 0.75 * bounce, velocity.z);
            if (!entity.level().isClientSide && velocity.y < -0.1 && !(entity instanceof ItemEntity)
                    && !(entity instanceof PrimedTnt)) {
                entity.level().playSound(null, entity.blockPosition(), net.minecraft.sounds.SoundEvents.SLIME_BLOCK_FALL,
                        SoundSource.BLOCKS);
            }
        }
    }
}
