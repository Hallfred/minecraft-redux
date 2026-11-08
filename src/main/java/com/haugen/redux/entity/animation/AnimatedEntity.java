package com.haugen.redux.entity.animation;

import com.haugen.redux.entity.animation.animator.context.AnimationContextTracker;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import java.util.List;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public interface AnimatedEntity {
    AnimationContextTracker getAnimationContextTracker();

    List<AnimationHolder> getTrackedAnimations();

    AnimationHolder getMovementAnimation();

    int getCurrentAnimationTick();

    void setCurrentAnimationTick(int currentAnimationTick);

    @Nullable
    AnimationHolder getAnimationByPose();

    default AnimationLoader animationCatalog() {
        return ((Entity) this).level().isClientSide
                ? AnimationLoader.CLIENT
                : AnimationLoader.INSTANCE;
    }

    default boolean advancesPoseAnimation() { return true; }
    default int poseAnimationStartTick(int tick) { return tick; }
    default void onPoseAnimationTick() {}

    default void updateKeyframeAnimations() {
        var entity = (Entity) this;
        boolean advance = !entity.level().isClientSide && advancesPoseAnimation();
        if (advance) updateCurrentAnimationTick();
        var selected = getAnimationByPose();
        if (selected != null && getAnimationContextTracker().playback()
                .select(getTrackedAnimations(), selected, poseAnimationStartTick(entity.tickCount)) && advance) {
            setCurrentAnimationTick(selected.get(animationCatalog()).lengthInTicks(getAnimationSpeedModifier()));
        }
    }

    default int getCurrentKeyframeAnimationTick() {
        AnimationHolder animationHolder = this.getAnimationByPose();

        if (animationHolder == null) {
            return 0;
        }

        int totalAnimationTicks = animationHolder.get(animationCatalog()).lengthInTicks(this.getAnimationSpeedModifier());
        int remainingAnimationTicks = this.getCurrentAnimationTick();

        return totalAnimationTicks - remainingAnimationTicks;
    }

    default float getAnimationSpeedModifier() {
        return 1.0F;
    }

    default void updateCurrentAnimationTick() {
        if (!this.isAnyKeyframeAnimationRunning()) {
            return;
        }

        this.setCurrentAnimationTick(this.getCurrentAnimationTick() - 1);
        onPoseAnimationTick();

        if (this.getCurrentAnimationTick() > 1) {
            return;
        }

        for (AnimationHolder animationHolder : this.getTrackedAnimations()) {
            if (!animationHolder.get(animationCatalog()).looping()) {
                continue;
            }

            var keyframeAnimationContext = this.getAnimationContextTracker().get(animationHolder);

            if (!keyframeAnimationContext.isRunning()) {
                continue;
            }

            this.setCurrentAnimationTick(animationHolder.get(animationCatalog()).lengthInTicks(this.getAnimationSpeedModifier()));
        }
    }

    default boolean isAnyKeyframeAnimationRunning() {
        return this.getCurrentAnimationTick() > 0;
    }

    default boolean isKeyframeAnimationAtLastKeyframe(AnimationHolder animationHolder) {
        return this.getAnimationContextTracker().get(animationHolder).isAtLastKeyframe(animationHolder.get(animationCatalog()).lengthInTicks(this.getAnimationSpeedModifier()));
    }

    default boolean isKeyframeAnimationRunning(AnimationHolder animationHolder) {
        return this.getAnimationContextTracker().get(animationHolder).isRunning();
    }

    default void startKeyframeAnimation(AnimationHolder animationHolder, int initialTick) {
        getAnimationContextTracker().playback().start(animationHolder, initialTick);
    }

    default void stopRunningAnimations() {
        getAnimationContextTracker().playback().stopAll();
        setCurrentAnimationTick(0);
    }

    default void stopKeyframeAnimation(AnimationHolder animationHolder) {
        getAnimationContextTracker().playback().stop(animationHolder);
    }
}
