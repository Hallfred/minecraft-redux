package com.haugen.redux.block;

import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.entity.CreakingEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.UUID;

public final class CreakingHeartBlock extends RotatedPillarBlock implements EntityBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public CreakingHeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
    }

    @Override
    public MapCodec<RotatedPillarBlock> codec() {
        return simpleCodec(CreakingHeartBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Heart(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server) || type != DropMobs.HEART) return null;
        return (ignored, pos, current, entity) -> ((Heart) entity).tick(server, pos, current);
    }

    public static final class Heart extends BlockEntity {
        private UUID creakingId;
        private BlockPos lastMobPosition;
        private long nextResinTime;
        private int missingTicks;

        public Heart(BlockPos pos, BlockState state) {
            super(DropMobs.HEART, pos, state);
        }

        private void tick(ServerLevel level, BlockPos pos, BlockState state) {
            if (Math.floorMod(level.getGameTime() + pos.hashCode(), 20) != 0) return;
            Direction axis = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS));
            boolean active = presentLog(level, pos.relative(axis), axis.getAxis())
                    && presentLog(level, pos.relative(axis.getOpposite()), axis.getAxis());
            if (active != state.getValue(ACTIVE)) {
                level.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_CLIENTS);
            }
            Entity mob = creakingId == null ? null : level.getEntity(creakingId);
            boolean canSpawn = active && level.isNight() && level.getDifficulty() != Difficulty.PEACEFUL;
            if (mob != null && (!canSpawn || !mob.isAlive())) {
                mob.discard();
                mob = null;
                clearLink();
            }
            if (mob != null) {
                missingTicks = 0;
                if (!mob.blockPosition().equals(lastMobPosition)) {
                    lastMobPosition = mob.blockPosition();
                    setChanged();
                }
                return;
            }
            if (creakingId != null) {
                if (lastMobPosition == null || !level.isPositionEntityTicking(lastMobPosition)) return;
                if (++missingTicks < 3) return;
                clearLink();
            }
            if (canSpawn && level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 20, true) != null) {
                trySpawn(level, pos);
            }
        }

        private static boolean presentLog(ServerLevel level, BlockPos pos, Direction.Axis axis) {
            BlockState state = level.getBlockState(pos);
            return state.is(WoodContent.PALE_OAK.log()) && state.getValue(AXIS) == axis;
        }

        private void trySpawn(ServerLevel level, BlockPos pos) {
            CreakingEntity creaking = DropMobs.CREAKING.create(level);
            if (creaking == null) return;
            for (int attempt = 0; attempt < 12; attempt++) {
                BlockPos candidate = pos.offset(level.random.nextInt(17) - 8, -5, level.random.nextInt(17) - 8);
                if (!level.hasChunkAt(candidate) || candidate.closerThan(pos, 2)) continue;
                for (int height = 0; height < 9; height++, candidate = candidate.above()) {
                    if (!level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP)
                            || !level.isEmptyBlock(candidate) || !level.isEmptyBlock(candidate.above())) continue;
                    creaking.moveTo(candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5,
                            level.random.nextFloat() * 360, 0);
                    if (!level.noCollision(creaking)) continue;
                    creaking.link(pos);
                    if (level.addFreshEntity(creaking)) {
                        creakingId = creaking.getUUID();
                        lastMobPosition = candidate;
                        setChanged();
                        return;
                    }
                }
            }
        }

        public void onHit(ServerLevel level, CreakingEntity mob) {
            if (!mob.getUUID().equals(creakingId) || level.getGameTime() < nextResinTime) return;
            nextResinTime = level.getGameTime() + 100;
            level.sendParticles(ParticleTypes.WAX_ON, mob.getX(), mob.getY(0.7), mob.getZ(), 8, 0.3, 0.4, 0.3, 0);
            level.sendParticles(ParticleTypes.WAX_ON, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0);
            int placed = 0;
            for (int attempt = 0; attempt < 24 && placed < 3; attempt++) {
                BlockPos log = worldPosition.offset(level.random.nextInt(5) - 2,
                        level.random.nextInt(7) - 3, level.random.nextInt(5) - 2);
                if (!level.hasChunkAt(log) || !level.getBlockState(log).is(WoodContent.PALE_OAK.log())) continue;
                Direction direction = Direction.getRandom(level.random);
                BlockPos pos = log.relative(direction);
                if (!level.hasChunkAt(pos)) continue;
                BlockState current = level.getBlockState(pos);
                if (!current.isAir() && !current.is(Blocks.WATER) && !current.is(DropBlocks.RESIN_CLUMP)) continue;
                BlockState resin = DropBlocks.RESIN_CLUMP.getStateForPlacement(current, level, pos, direction.getOpposite());
                if (resin != null && level.setBlockAndUpdate(pos, resin.setValue(BlockStateProperties.WATERLOGGED,
                        !current.getFluidState().isEmpty()))) placed++;
            }
            setChanged();
        }

        private void clearLink() {
            creakingId = null;
            lastMobPosition = null;
            missingTicks = 0;
            setChanged();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (creakingId != null) {
                tag.putUUID("Creaking", creakingId);
                tag.putLong("LastCreakingPos", lastMobPosition.asLong());
            }
            tag.putLong("NextResinTime", nextResinTime);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            creakingId = tag.hasUUID("Creaking") ? tag.getUUID("Creaking") : null;
            lastMobPosition = creakingId != null ? BlockPos.of(tag.getLong("LastCreakingPos")) : null;
            nextResinTime = tag.getLong("NextResinTime");
            missingTicks = 0;
        }
    }
}
