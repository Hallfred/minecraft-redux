package com.haugen.redux.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import com.haugen.redux.constants.EndermanConstantAnimations;
import com.haugen.redux.entity.base.BaseEnderman;
import com.haugen.redux.entity.projectile.EnderBullet;
import java.util.EnumSet;

public class EndIslandsEnderman extends BaseEnderman {
    private static final EntityDataAccessor<Boolean> DATA_POSSESSING = SynchedEntityData.defineId(EndIslandsEnderman.class, EntityDataSerializers.BOOLEAN);

    public EndIslandsEnderman(EntityType<? extends EnderMan> entityType, Level level) {
        super(entityType, level);
        xpReward = 42;
    }

    public static @NotNull AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 80.0)
            .add(Attributes.MOVEMENT_SPEED, 0.21)
            .add(Attributes.ATTACK_DAMAGE, 10.0)
            .add(Attributes.FOLLOW_RANGE, 32);
    }

    public static boolean checkMonsterSpawnRules(@NotNull EntityType<? extends Monster> type, ServerLevelAccessor level, @NotNull MobSpawnType spawnType, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (random.nextInt(20) != 0) return false;
        return BaseEnderman.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "possessing_controller", 5, state -> {
            if (!entityData.get(DATA_POSSESSING)) return PlayState.STOP;
            state.getController().setAnimation(EndermanConstantAnimations.POSSESS);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new EndIslandsEndermanSummonProjectileGoal());
        targetSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(
                this, net.minecraft.world.entity.player.Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_POSSESSING, false);
    }

    @Override
    public boolean canOpenMouth() {
        return false;
    }

    @Override
    public boolean playRunAnimWhenAngry() {
        return false;
    }

    @Override
    public boolean canShake() {
        return false;
    }

    @Override
    public boolean isProvokedByEyeContact() {
        return false;
    }

    @Override
    public boolean isAlwaysHostile() {
        return true;
    }

    @Override
    public boolean canTeleport() {
        return false;
    }

    @Override
    public double getVisionRange() {
        return 32.0;
    }

    @Override
    public boolean canPickupBlocks() {
        return false;
    }

    @Override
    public boolean speedUpWhenAngry() {
        return false;
    }

    @Override
    public void die(@NotNull DamageSource damageSource) {
        super.die(damageSource);
        if (!level().isClientSide() && getTarget() != null) {
            spawnProjectiles(getTarget());
        }
    }

    public void spawnProjectiles(Entity target) {
        if (level().isClientSide()) return;
        for (int i = 0; i < 3; i++) {
            EnderBullet bullet = new EnderBullet(level(), this, target, getDirection().getAxis());
            bullet.setPos(
                getX() + (random.nextDouble() - 0.5) * 2.0,
                getY() + 1 + (random.nextDouble() - 0.5) * 2.0,
                getZ() + (random.nextDouble() - 0.5) * 2.0
            );
            level().addFreshEntity(bullet);
        }
    }

    public boolean isPossessing() {
        return entityData.get(DATA_POSSESSING);
    }


    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDERMAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource damageSource) {
        return SoundEvents.ENDERMAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENDERMAN_DEATH;
    }

    @Override
    public SoundEvent getStareSound() {
        return SoundEvents.ENDERMAN_STARE;
    }

    public class EndIslandsEndermanSummonProjectileGoal extends Goal {
        protected int summonTicks;
        protected int nextAttackTickCount = 400;

        public EndIslandsEndermanSummonProjectileGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && tickCount >= nextAttackTickCount;
        }
        @Override
        public boolean canContinueToUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && this.summonTicks > 0;
        }

        @Override
        public void start() {
            entityData.set(DATA_POSSESSING, true);
            this.nextAttackTickCount = tickCount + 400;
            this.summonTicks = 28;
        }

        @Override
        public void stop() {
            entityData.set(DATA_POSSESSING, false);
            LivingEntity target = getTarget();
            if (summonTicks > 0 || target == null || !target.isAlive()) return;
            level().getEntitiesOfClass(EnderMan.class, getBoundingBox().inflate(15.0),
                    enderman -> enderman != EndIslandsEnderman.this && enderman.isAlive())
                    .forEach(enderman -> enderman.setTarget(target));
            playSound(SoundEvents.SHULKER_SHOOT, 1.0f, 1.0f);
            spawnProjectiles(target);
            playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0f, 1.0f);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
        @Override
        public void tick() {
            --this.summonTicks;
            navigation.stop();
            if (getTarget() != null) getLookControl().setLookAt(getTarget(), 30.0F, 30.0F);
        }
    }
}
