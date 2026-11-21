package com.haugen.redux.block;

import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.drop.PaleGardenDaylight;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.entity.CreakingEntity;
import com.haugen.redux.registry.ReduxSoundEvents;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class CreakingHeartBlock extends RotatedPillarBlock implements EntityBlock {
    public static final EnumProperty<HeartState> STATE = EnumProperty.create("state", HeartState.class);
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    private static final int MAX_MOB_DISTANCE = 32;

    public enum HeartState implements StringRepresentable {
        DISABLED("disabled"), DORMANT("dormant"), AWAKE("awake");

        private final String name;

        HeartState(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public CreakingHeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STATE, HeartState.DISABLED).setValue(NATURAL, false));
    }

    @Override
    public MapCodec<RotatedPillarBlock> codec() {
        return simpleCodec(CreakingHeartBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STATE, NATURAL);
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

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!replacement.is(this) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof Heart heart) {
            Entity mob = heart.creakingId == null ? null : server.getEntity(heart.creakingId);
            if (mob instanceof CreakingEntity) mob.discard();
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Heart heart ? heart.signal : 0;
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity,
                              ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level instanceof ServerLevel server && state.getValue(NATURAL)) {
            popExperience(server, pos, 20 + server.random.nextInt(5));
        }
    }

    public static final class Heart extends BlockEntity {
        private static final DustParticleOptions RESIN_TRAIL = new DustParticleOptions(
                new Vector3f(1.0F, 0.38F, 0.08F), 1);
        private UUID creakingId;
        private BlockPos lastMobPosition;
        private long nextResinTime;
        private int missingTicks;
        private int overlappingTicks;
        private int signal;

        public Heart(BlockPos pos, BlockState state) {
            super(DropMobs.HEART, pos, state);
        }

        private void tick(ServerLevel level, BlockPos pos, BlockState state) {
            if (Math.floorMod(level.getGameTime() + pos.hashCode(), 20) != 0) return;
            Direction axis = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS));
            boolean aligned = presentLog(level, pos.relative(axis), axis.getAxis())
                    && presentLog(level, pos.relative(axis.getOpposite()), axis.getAxis());
            boolean night = PaleGardenDaylight.isNight(level);
            HeartState desired = aligned ? (night ? HeartState.AWAKE : HeartState.DORMANT) : HeartState.DISABLED;
            if (desired != state.getValue(STATE)) {
                level.setBlock(pos, state.setValue(STATE, desired), Block.UPDATE_CLIENTS);
            }
            Entity mob = creakingId == null ? null : level.getEntity(creakingId);
            boolean canSpawn = desired == HeartState.AWAKE && level.getDifficulty() != Difficulty.PEACEFUL;
            double distance = mob == null ? MAX_MOB_DISTANCE : mob.position().distanceTo(Vec3.atCenterOf(pos));
            if (mob != null && (!(mob instanceof CreakingEntity) || !canSpawn || !mob.isAlive()
                    || distance > MAX_MOB_DISTANCE || playerStuckInside(level, mob))) {
                if (mob instanceof CreakingEntity) mob.discard();
                mob = null;
                clearLink();
            }
            int nextSignal = mob == null ? 0 : Mth.clamp(15 - (int)(distance * 15 / MAX_MOB_DISTANCE), 0, 15);
            if (signal != nextSignal) {
                signal = nextSignal;
                level.updateNeighbourForOutputSignal(pos, state.getBlock());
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
            if (canSpawn && level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 32, true) != null) {
                trySpawn(level, pos);
            }
        }

        public boolean owns(CreakingEntity mob) {
            return mob.getUUID().equals(creakingId);
        }

        private boolean playerStuckInside(ServerLevel level, Entity mob) {
            if (level.getEntitiesOfClass(Player.class, mob.getBoundingBox(), CreakingEntity::canEngage).isEmpty()) {
                overlappingTicks = 0;
            } else {
                overlappingTicks += 20;
            }
            return overlappingTicks >= 100;
        }

        private static boolean presentLog(ServerLevel level, BlockPos pos, Direction.Axis axis) {
            if (!level.hasChunkAt(pos)) return false;
            BlockState state = level.getBlockState(pos);
            return state.is(WoodContent.PALE_OAK.log()) && state.getValue(AXIS) == axis;
        }

        private void trySpawn(ServerLevel level, BlockPos pos) {
            CreakingEntity creaking = DropMobs.CREAKING.create(level);
            if (creaking == null) return;
            for (int attempt = 0; attempt < 12; attempt++) {
                BlockPos candidate = pos.offset(level.random.nextInt(25) - 12, 4, level.random.nextInt(25) - 12);
                if (!level.isPositionEntityTicking(candidate) || !level.getWorldBorder().isWithinBounds(candidate)) continue;
                for (int height = 0; height < 17; height++, candidate = candidate.below()) {
                    BlockPos floor = candidate.below();
                    BlockState support = level.getBlockState(floor);
                    if (candidate.closerThan(pos, 2) || support.getBlock() instanceof LeavesBlock
                            || !support.isFaceSturdy(level, floor, Direction.UP)) continue;
                    creaking.moveTo(candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5,
                            level.random.nextFloat() * 360, 0);
                    if (!level.noCollision(creaking) || level.containsAnyLiquid(creaking.getBoundingBox())) continue;
                    creaking.link(pos);
                    if (level.addFreshEntity(creaking)) {
                        creakingId = creaking.getUUID();
                        lastMobPosition = candidate;
                        setChanged();
                        creaking.playSound(ReduxSoundEvents.CREAKING_SPAWN.get(), 1, 1);
                        return;
                    }
                }
            }
        }

        public void onHit(ServerLevel level, CreakingEntity mob) {
            if (!owns(mob)) return;
            Vec3 from = mob.position().add(0, mob.getBbHeight() * 0.65, 0);
            Vec3 to = Vec3.atCenterOf(worldPosition);
            for (int i = 1; i <= 16; i++) {
                Vec3 point = from.lerp(to, i / 17.0);
                level.sendParticles(RESIN_TRAIL, point.x, point.y, point.z, 1, 0.08, 0.08, 0.08, 0);
            }
            if (level.getGameTime() < nextResinTime) return;
            nextResinTime = level.getGameTime() + 100;
            int placed = 0;
            int target = 2 + level.random.nextInt(2);
            var logs = connectedLogs(level);
            for (int attempt = 0; attempt < 24 && placed < target && !logs.isEmpty(); attempt++) {
                BlockPos log = logs.get(level.random.nextInt(logs.size()));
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

        private List<BlockPos> connectedLogs(ServerLevel level) {
            var logs = new ArrayList<BlockPos>();
            BlockPos.breadthFirstTraversal(worldPosition, 3, 64, (pos, next) -> {
                for (Direction direction : Direction.values()) next.accept(pos.relative(direction));
            }, pos -> {
                if (pos.equals(worldPosition)) return true;
                if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(WoodContent.PALE_OAK.log())) return false;
                logs.add(pos);
                return true;
            });
            return logs;
        }

        private void clearLink() {
            creakingId = null;
            lastMobPosition = null;
            missingTicks = 0;
            overlappingTicks = 0;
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
