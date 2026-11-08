package com.haugen.redux.client.entity.model.animation;

import com.haugen.redux.client.entity.animation.animator.KeyframeAnimator;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.AnimationState;
import com.haugen.redux.entity.animation.animator.context.AnimationContextTracker;
import com.haugen.redux.entity.animation.animator.context.KeyframeAnimationContext;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import org.joml.Vector3f;

public final class KeyframeModelAnimator {
    private static final Vector3f TEMP = new Vector3f();

    public static void updateKeyframeAnimations(

            HierarchicalModel<?> model,

            AnimationContextTracker animationContextTracker,
            List<AnimationHolder> animations,
            int currentTick,
            float animationProgress,
            float speedModifier
    ) {
        animations.forEach((keyframeAnimation -> updateKeyframeAnimation(model, animationContextTracker, keyframeAnimation, currentTick, animationProgress, speedModifier)));
    }

    public static void updateMovementKeyframeAnimations(

            HierarchicalModel<?> model,

            AnimationHolder movementAnimation,
            float limbAngle,
            float limbDistance,
            float limbAngleScale,
            float limbDistanceScale,
            float speedModifier
    ) {
        long runningTime = (long) (limbAngle * 50.0F * limbAngleScale);
        float scale = Math.min(limbDistance * limbDistanceScale, 1.0F);
        updateMovementKeyframeAnimation(model, movementAnimation, runningTime, scale, speedModifier);
    }

    public static void updateStaticKeyframeAnimation(

            HierarchicalModel<?> model,

            AnimationContextTracker animationContextTracker,
            AnimationHolder animationHolder,
            int currentTick,
            float animationProgress,
            float speedModifier
    ) {
        var animation = animationHolder.get(AnimationLoader.CLIENT);

        KeyframeAnimationContext keyframeAnimationContext = animationContextTracker.get(animationHolder);
        keyframeAnimationContext.setCurrentTick(currentTick);
        AnimationState animationState = keyframeAnimationContext.getAnimationState();

        if (!animationState.isStarted()) {
            animationState.start(currentTick);
        }

        animationState.updateTime(animationProgress, 1.0F);
        KeyframeAnimator.animateKeyframe(model, animation, animationState.getAccumulatedTime(), 1.0F, TEMP, speedModifier);
    }

    public static void updateKeyframeAnimation(

            HierarchicalModel<?> model,

            AnimationContextTracker animationContextTracker,
            AnimationHolder animationHolder,
            int currentTick,
            float animationProgress,
            float speedModifier
    ) {
        var animation = animationHolder.get(AnimationLoader.CLIENT);

        KeyframeAnimationContext keyframeAnimationContext = animationContextTracker.get(animationHolder);
        keyframeAnimationContext.setCurrentTick(currentTick);
        AnimationState animationState = keyframeAnimationContext.getAnimationState();

        animationState.ifStarted((state) -> {
            state.updateTime(animationProgress, 1.0F);
            KeyframeAnimator.animateKeyframe(model, animation, state.getAccumulatedTime(), 1.0F, TEMP, speedModifier);
        });
    }

    public static void updateMovementKeyframeAnimation(

            HierarchicalModel<?> model,

            AnimationHolder movementAnimation,
            long runningTime,
            float scale,
            float speedModifier
    ) {
        AnimationDefinition animation = movementAnimation.get(AnimationLoader.CLIENT);
        KeyframeAnimator.animateKeyframe(model, animation, runningTime, scale, TEMP, speedModifier);
    }
}