package com.haugen.redux.entity;

import com.haugen.redux.block.CreakingHeartBlock;
import com.haugen.redux.content.drop.DropBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CreakingEntity extends Monster {
    private static final EntityDataAccessor<Boolean> WATCHED =
            SynchedEntityData.defineId(CreakingEntity.class, EntityDataSerializers.BOOLEAN);
    private BlockPos heart;

    public CreakingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WATCHED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, false) {
            @Override public boolean canUse() { return !watched() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !watched() && super.canContinueToUse(); }
        });
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean watched() {
        return entityData.get(WATCHED);
    }

    public void link(BlockPos pos) {
        heart = pos.immutable();
        restrictTo(heart, 18);
        setPersistenceRequired();
    }

    @Override
    public void aiStep() {
        if (level() instanceof ServerLevel level) {
            if (heart != null && (level.isDay() || level.hasChunkAt(heart)
                    && !level.getBlockState(heart).is(DropBlocks.CREAKING_HEART))) {
                discard();
                return;
            }
            boolean seen = level.players().stream().anyMatch(this::observedBy);
            entityData.set(WATCHED, seen);
            if (seen) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
            }
            if (heart != null && blockPosition().distSqr(heart) > 20 * 20) getNavigation().moveTo(
                    heart.getX() + 0.5, heart.getY(), heart.getZ() + 0.5, 1);
        }
        super.aiStep();
    }

    private boolean observedBy(Player player) {
        if (player.isSpectator() || distanceToSqr(player) > 24 * 24 || !player.hasLineOfSight(this)) return false;
        Vec3 toEyes = getEyePosition().subtract(player.getEyePosition()).normalize();
        return player.getViewVector(1).dot(toEyes) > 0.97;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (heart == null || source.is(DamageTypes.GENERIC_KILL)) return super.hurt(source, amount);
        if (source.getEntity() instanceof Player && level() instanceof ServerLevel level
                && level.getBlockEntity(heart) instanceof CreakingHeartBlock.Heart heartEntity) {
            heartEntity.onHit(level, this);
        }
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (heart != null) tag.putLong("HeartPos", heart.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HeartPos")) link(BlockPos.of(tag.getLong("HeartPos")));
    }
}
