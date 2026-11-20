package com.haugen.redux.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class GeyserBlock extends Block {
    private static final int MAX_WATER_DEPTH = 4;
    private final boolean sulfur;

    public GeyserBlock(Properties properties, boolean sulfur) {
        super(properties);
        this.sulfur = sulfur;
    }

    @Override
    protected MapCodec<GeyserBlock> codec() {
        return simpleCodec(properties -> new GeyserBlock(properties, sulfur));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (side.getAxis().isVertical()) level.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Restart submerged vents from saves written before they had scheduled ticks.
        if (hasSourceWater(level, pos.above())) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!hasSourceWater(level, pos.above())) return;
        int depth = waterDepth(level, pos);
        if (depth == 0) {
            // A plug or an extra water block can change without updating the vent directly.
            level.scheduleTick(pos, this, 20);
            return;
        }

        BlockPos surface = pos.above(depth + 1);
        BlockPos support = pos.below();
        int delay = 10;
        if (!sulfur || level.getFluidState(support).isSourceOfType(Fluids.LAVA)) {
            erupt(level, pos, surface, depth, level.getGameTime() % 8 == 0);
            delay = 1;
        } else if (level.getBlockState(support).is(Blocks.MAGMA_BLOCK)) {
            int eruptionTicks = 20 * depth;
            int dormantTicks = 300 + 200 * (depth - 1);
            // Offset nearby vents and keep their cycles consistent across chunk reloads.
            long phase = Math.floorMod(level.getGameTime() + Mth.getSeed(pos), dormantTicks + eruptionTicks);
            if (phase < eruptionTicks) {
                erupt(level, pos, surface, depth, phase % 8 == 0);
                delay = 1;
            } else {
                ventGas(level, surface);
                delay = (int) Math.min(delay, dormantTicks + eruptionTicks - phase);
            }
        } else {
            ventGas(level, surface);
        }
        level.scheduleTick(pos, this, delay);
    }

    private static boolean hasSourceWater(Level level, BlockPos pos) {
        return level.getFluidState(pos).isSourceOfType(Fluids.WATER);
    }

    private static int waterDepth(Level level, BlockPos pos) {
        for (int depth = 0; depth <= MAX_WATER_DEPTH; depth++) {
            BlockPos above = pos.above(depth + 1);
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) return 0;
            if (!hasSourceWater(level, above)) return level.getFluidState(above).isEmpty() ? depth : 0;
        }
        return 0;
    }

    private static void ventGas(ServerLevel level, BlockPos surface) {
        Vec3 center = Vec3.atCenterOf(surface);
        level.sendParticles(ParticleTypes.SNEEZE, center.x, center.y, center.z, 3, 0.35, 0.2, 0.35, 0.01);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(surface).inflate(2.5, 1, 2.5),
                candidate -> candidate.isAlive() && !candidate.isSpectator())) {
            Vec3 eye = entity.getEyePosition();
            if (eye.distanceToSqr(center) > 9 || !hasSourceWater(level, BlockPos.containing(eye.subtract(0, 1, 0)))) continue;
            var path = new ClipContext(center, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity);
            if (level.clip(path).getType() == HitResult.Type.MISS) {
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80));
            }
        }
    }

    private static void erupt(ServerLevel level, BlockPos pos, BlockPos surface, int depth, boolean showPlume) {
        int height = 0;
        while (height < 6 * depth) {
            BlockPos above = pos.above(height + 1);
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) break;
            height++;
        }
        AABB column = new AABB(pos.above()).expandTowards(0, height - 1, 0);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, column,
                candidate -> candidate.isAlive() && !candidate.isPassenger())) {
            launch(entity);
        }
        if (showPlume) {
            level.sendParticles(ParticleTypes.CLOUD, surface.getX() + 0.5, surface.getY() + 0.15,
                    surface.getZ() + 0.5, 10, 0.2, 0.15, 0.2, 0.13);
            if (level.getGameTime() % 40 < 8) {
                level.playSound(null, surface, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 1, 0.8F);
            }
        }
    }

    private static void launch(Entity entity) {
        if (entity.isShiftKeyDown() || entity.isSpectator() || entity.getDeltaMovement().y >= 0.85
                || entity instanceof Player player && player.getAbilities().flying) return;
        Vec3 velocity = entity.getDeltaMovement();
        entity.setDeltaMovement(velocity.x, 0.85, velocity.z);
        entity.resetFallDistance();
        entity.hasImpulse = true;
        entity.hurtMarked = true;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!sulfur && !level.isClientSide && level.getFluidState(pos.above()).isEmpty()) launch(entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (hasSourceWater(level, pos.above())) {
            level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, pos.getX() + random.nextDouble(),
                    pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0.1, 0);
        } else if (!sulfur && level.isEmptyBlock(pos.above())) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.12, 0);
        }
    }
}
