package com.haugen.redux.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AlligatorEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.alligator.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.alligator.walk");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.alligator.swim");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("animation.alligator.bite");

    // GeckoLib's isMoving() may briefly report false while the mob is still
    // walking (especially during client position interpolation). Keep the
    // locomotion animation playing through short false negatives.
    private static final int MOVE_GRACE_TICKS = 6;
    private static final double MOVE_SPEED_THRESHOLD_SQR = 0.000025D;
    private int lastObservedMovementTick = -100;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public AlligatorEntity(EntityType<? extends AlligatorEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // For the first milestone, it only bites in self-defense.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean successful = super.doHurtTarget(target);
        if (successful && !this.level().isClientSide()) {
            this.triggerAnim("bite", "bite");
        }
        return successful;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 3, state -> {
            boolean movingThisFrame = state.isMoving()
                    || this.getDeltaMovement().horizontalDistanceSqr() > MOVE_SPEED_THRESHOLD_SQR;

            if (movingThisFrame) {
                lastObservedMovementTick = this.tickCount;
            }

            boolean stillWalking = movingThisFrame
                    || this.tickCount - lastObservedMovementTick <= MOVE_GRACE_TICKS;

            if (stillWalking) {
                return state.setAndContinue(this.isInWater() ? SWIM : WALK);
            }
            return state.setAndContinue(IDLE);
        }));
        controllers.add(new AnimationController<>(this, "bite", 0, state -> PlayState.STOP)
                .triggerableAnim("bite", BITE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
