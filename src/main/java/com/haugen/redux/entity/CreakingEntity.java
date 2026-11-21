package com.haugen.redux.entity;

import com.haugen.redux.block.CreakingHeartBlock;
import com.haugen.redux.content.drop.PaleGardenDaylight;
import com.haugen.redux.registry.ReduxSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CreakingEntity extends Monster {
    private static final EntityDataAccessor<Boolean> WATCHED =
            SynchedEntityData.defineId(CreakingEntity.class, EntityDataSerializers.BOOLEAN);
    private BlockPos heart;
    private boolean alert;

    public CreakingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32);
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
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false) {
            @Override public boolean canUse() { return alert && super.canUse(); }
            @Override public boolean canContinueToUse() { return alert && super.canContinueToUse(); }
        });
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
            if (heart != null && (!PaleGardenDaylight.isNight(level) || level.getDifficulty() == Difficulty.PEACEFUL
                    || (level.hasChunkAt(heart)
                    && !(level.getBlockEntity(heart) instanceof CreakingHeartBlock.Heart home && home.owns(this))))) {
                discard();
                return;
            }
            updateGaze(level);
            if (watched()) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
            }
        }
        super.aiStep();
    }

    private void updateGaze(ServerLevel level) {
        boolean nearby = false;
        boolean watched = false;
        for (Player player : level.players()) {
            if (!canEngage(player)) continue;
            double distance = distanceToSqr(player);
            if (distance > 32 * 32) continue;
            nearby = true;
            if ((alert || distance <= 12 * 12) && observedBy(player)) watched = true;
        }
        alert = nearby && (alert || watched);
        if (!alert) {
            setTarget(null);
            getNavigation().stop();
        }
        if (watched != watched()) {
            entityData.set(WATCHED, watched);
            playSound((watched ? ReduxSoundEvents.CREAKING_FREEZE : ReduxSoundEvents.CREAKING_UNFREEZE).get(), 1, 1);
        }
    }

    public static boolean canEngage(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private boolean observedBy(Player player) {
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN) || !player.hasLineOfSight(this)) return false;
        Vec3 eyes = player.getEyePosition();
        Vec3 view = player.getViewVector(1);
        return lookingAt(eyes, view, getEyePosition()) || lookingAt(eyes, view, position().add(0, getBbHeight() * 0.5, 0));
    }

    private static boolean lookingAt(Vec3 eyes, Vec3 view, Vec3 target) {
        Vec3 offset = target.subtract(eyes);
        double distance = offset.length();
        return distance < 0.1 || view.dot(offset) > distance - 0.1;
    }

    @Override
    protected boolean isImmobile() {
        return watched() || super.isImmobile();
    }

    @Override
    public boolean isPushable() {
        return !watched() && super.isPushable();
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return heart == null && super.canUsePortal(allowPassengers);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (heart == null || source.is(DamageTypes.GENERIC_KILL)) return super.hurt(source, amount);
        if (!(level() instanceof ServerLevel level)) return false;
        Entity attacker = source.getEntity();
        if (attacker != null) {
            playSound(ReduxSoundEvents.CREAKING_TWITCH.get(), 1, 1);
            if ((attacker instanceof Player || attacker instanceof TamableAnimal pet && pet.getOwner() instanceof Player)
                    && level.hasChunkAt(heart) && level.getBlockEntity(heart) instanceof CreakingHeartBlock.Heart heartEntity) {
                heartEntity.onHit(level, this);
            }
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
