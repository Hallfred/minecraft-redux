package com.haugen.redux.block;

import com.haugen.redux.content.drop.DropBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class PaleMossCarpetBlock extends Block implements BonemealableBlock {
    public static final BooleanProperty BASE = BlockStateProperties.BOTTOM;
    private static final Map<Direction, EnumProperty<WallSide>> SIDES = new EnumMap<>(Direction.class);
    private static final VoxelShape BASE_SHAPE = box(0, 0, 0, 16, 1, 16);
    private static final MapCodec<PaleMossCarpetBlock> CODEC = simpleCodec(PaleMossCarpetBlock::new);

    static {
        SIDES.put(Direction.NORTH, BlockStateProperties.NORTH_WALL);
        SIDES.put(Direction.EAST, BlockStateProperties.EAST_WALL);
        SIDES.put(Direction.SOUTH, BlockStateProperties.SOUTH_WALL);
        SIDES.put(Direction.WEST, BlockStateProperties.WEST_WALL);
    }

    public PaleMossCarpetBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(BASE, true);
        for (EnumProperty<WallSide> property : SIDES.values()) state = state.setValue(property, WallSide.NONE);
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<PaleMossCarpetBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BASE, SIDES.get(Direction.NORTH), SIDES.get(Direction.EAST),
                SIDES.get(Direction.SOUTH), SIDES.get(Direction.WEST));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return updateSides(defaultBlockState(), context.getLevel(), context.getClickedPos(), true);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            BlockState topper = createTopper(level, pos, level.getRandom()::nextBoolean);
            if (!topper.isAir()) level.setBlockAndUpdate(pos.above(), topper);
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return state.getValue(BASE) ? !below.isAir() : below.is(this) && below.getValue(BASE);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        BlockState updated = updateSides(state, level, pos, false);
        return hasSide(updated) ? updated : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getValue(BASE) ? BASE_SHAPE : Shapes.empty();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            WallSide side = state.getValue(SIDES.get(direction));
            if (side == WallSide.NONE) continue;
            double height = side == WallSide.TALL ? 16 : 10;
            VoxelShape sideShape = switch (direction) {
                case NORTH -> box(0, 0, 0, 16, height, 1);
                case SOUTH -> box(0, 0, 15, 16, height, 16);
                case WEST -> box(0, 0, 0, 1, height, 16);
                case EAST -> box(15, 0, 0, 16, height, 16);
                default -> Shapes.empty();
            };
            shape = Shapes.or(shape, sideShape);
        }
        return shape.isEmpty() ? Shapes.block() : shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BASE) ? BASE_SHAPE : Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        if (!state.getValue(BASE)) return false;
        return !createTopper(level, pos, () -> true).isAir();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockState topper = createTopper(level, pos, () -> true);
        if (!topper.isAir()) level.setBlockAndUpdate(pos.above(), topper);
    }

    private static BlockState updateSides(BlockState state, BlockGetter level, BlockPos pos, boolean createSides) {
        createSides |= state.getValue(BASE);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            EnumProperty<WallSide> property = SIDES.get(direction);
            BlockPos neighborPos = pos.relative(direction);
            BlockState neighbor = level.getBlockState(neighborPos);
            boolean supported = MultifaceBlock.canAttachTo(level, direction, neighborPos, neighbor);
            WallSide side = supported ? (createSides ? WallSide.LOW : state.getValue(property)) : WallSide.NONE;
            if (side == WallSide.LOW) {
                BlockState above = level.getBlockState(pos.above());
                if (above.is(DropBlocks.PALE_MOSS_CARPET) && !above.getValue(BASE)
                        && above.getValue(property) != WallSide.NONE) {
                    side = WallSide.TALL;
                }
                BlockState below = level.getBlockState(pos.below());
                if (!state.getValue(BASE) && below.is(DropBlocks.PALE_MOSS_CARPET)
                        && below.getValue(property) == WallSide.NONE) {
                    side = WallSide.NONE;
                }
            }
            state = state.setValue(property, side);
        }
        return state;
    }

    private static BlockState createTopper(BlockGetter level, BlockPos pos, BooleanSupplier keepSide) {
        BlockPos above = pos.above();
        BlockState previous = level.getBlockState(above);
        boolean isCarpet = previous.is(DropBlocks.PALE_MOSS_CARPET);
        if ((isCarpet && previous.getValue(BASE)) || (!isCarpet && !previous.canBeReplaced())) {
            return Blocks.AIR.defaultBlockState();
        }

        BlockState topper = updateSides(DropBlocks.PALE_MOSS_CARPET.defaultBlockState().setValue(BASE, false),
                level, above, true);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            EnumProperty<WallSide> property = SIDES.get(direction);
            if (topper.getValue(property) != WallSide.NONE && !keepSide.getAsBoolean()) {
                topper = topper.setValue(property, WallSide.NONE);
            }
        }
        return hasSide(topper) && !topper.equals(previous) ? topper : Blocks.AIR.defaultBlockState();
    }

    private static boolean hasSide(BlockState state) {
        if (state.getValue(BASE)) return true;
        return SIDES.values().stream().anyMatch(property -> state.getValue(property) != WallSide.NONE);
    }

    public static void placeAt(LevelAccessor level, BlockPos pos, RandomSource random, int flags) {
        BlockState carpet = updateSides(DropBlocks.PALE_MOSS_CARPET.defaultBlockState(), level, pos, true);
        level.setBlock(pos, carpet, flags);
        BlockState topper = createTopper(level, pos, random::nextBoolean);
        if (!topper.isAir()) {
            level.setBlock(pos.above(), topper, flags);
            level.setBlock(pos, updateSides(carpet, level, pos, true), flags);
        }
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        WallSide north = state.getValue(SIDES.get(Direction.NORTH));
        WallSide east = state.getValue(SIDES.get(Direction.EAST));
        WallSide south = state.getValue(SIDES.get(Direction.SOUTH));
        WallSide west = state.getValue(SIDES.get(Direction.WEST));
        return switch (rotation) {
            case CLOCKWISE_180 -> state.setValue(SIDES.get(Direction.NORTH), south)
                    .setValue(SIDES.get(Direction.EAST), west).setValue(SIDES.get(Direction.SOUTH), north)
                    .setValue(SIDES.get(Direction.WEST), east);
            case CLOCKWISE_90 -> state.setValue(SIDES.get(Direction.NORTH), west)
                    .setValue(SIDES.get(Direction.EAST), north).setValue(SIDES.get(Direction.SOUTH), east)
                    .setValue(SIDES.get(Direction.WEST), south);
            case COUNTERCLOCKWISE_90 -> state.setValue(SIDES.get(Direction.NORTH), east)
                    .setValue(SIDES.get(Direction.EAST), south).setValue(SIDES.get(Direction.SOUTH), west)
                    .setValue(SIDES.get(Direction.WEST), north);
            default -> state;
        };
    }

    @Override
    public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        WallSide north = state.getValue(SIDES.get(Direction.NORTH));
        WallSide east = state.getValue(SIDES.get(Direction.EAST));
        WallSide south = state.getValue(SIDES.get(Direction.SOUTH));
        WallSide west = state.getValue(SIDES.get(Direction.WEST));
        return switch (mirror) {
            case LEFT_RIGHT -> state.setValue(SIDES.get(Direction.NORTH), south)
                    .setValue(SIDES.get(Direction.SOUTH), north);
            case FRONT_BACK -> state.setValue(SIDES.get(Direction.EAST), west)
                    .setValue(SIDES.get(Direction.WEST), east);
            default -> state;
        };
    }

}
