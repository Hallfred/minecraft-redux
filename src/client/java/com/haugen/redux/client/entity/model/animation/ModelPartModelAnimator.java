package com.haugen.redux.client.entity.model.animation;

import com.haugen.redux.client.entity.animation.animator.ModelPartAnimator;
import com.haugen.redux.entity.animation.animator.ModelPartAnimationType;
import com.haugen.redux.entity.animation.animator.context.AnimationContextTracker;
import com.haugen.redux.entity.animation.animator.context.ModelPartAnimationContext;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

public final class ModelPartModelAnimator {
    public static void animateModelPartXPositionWithProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetX, float
                    progress
    ) {
        animateModelPartPositionWithProgress(
                animationContextTracker,
                modelPart,
                targetX,
                modelPart.y,
                modelPart.z,
                progress
        );
    }

    public static void animateModelPartYPositionWithProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetY,
            float progress
    ) {
        animateModelPartPositionWithProgress(
                animationContextTracker,
                modelPart,
                modelPart.x,
                targetY,
                modelPart.z,
                progress
        );
    }

    public static void animateModelPartZPositionWithProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetZ,
            float progress
    ) {
        animateModelPartPositionWithProgress(
                animationContextTracker,
                modelPart,
                modelPart.x,
                modelPart.y,
                targetZ,
                progress
        );
    }

    public static void animateModelPartPositionWithProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetX,
            float targetY,
            float targetZ,
            float progress
    ) {
        animateWithProgress(
                animationContextTracker,
                modelPart,
                ModelPartAnimationType.POSITION,
                targetX, targetY, targetZ,
                progress
        );
    }

    public static void animateModelPartXRotationBasedOnProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetX,
            float progress
    ) {
        animateModelPartRotationBasedOnProgress(
                animationContextTracker,
                modelPart,
                targetX,
                modelPart.yRot,
                modelPart.zRot,
                progress
        );
    }

    public static void animateModelPartYRotationBasedOnProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetY,
            float progress
    ) {
        animateModelPartRotationBasedOnProgress(
                animationContextTracker,
                modelPart,
                modelPart.xRot,
                targetY,
                modelPart.zRot,
                progress
        );
    }

    public static void animateZRotationBasedOnProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetZ,
            float progress
    ) {
        animateModelPartRotationBasedOnProgress(
                animationContextTracker,
                modelPart,
                targetZ,
                modelPart.yRot,
                modelPart.zRot,
                progress
        );
    }

    public static void animateModelPartRotationBasedOnProgress(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            float targetX,
            float targetY,
            float targetZ,
            float progress
    ) {
        animateWithProgress(
                animationContextTracker,
                modelPart,
                ModelPartAnimationType.ROTATION,
                targetX, targetY, targetZ,
                progress
        );
    }

    private static void animateWithProgress(
            AnimationContextTracker tracker, ModelPart part, ModelPartAnimationType type,
            float targetX, float targetY, float targetZ, float progress
    ) {
        var context = tracker.get(part, type);
        if (context == null) {
            context = switch (type) {
                case POSITION -> ModelPartAnimationContext.createWithProgress(progress,
                        targetX, targetY, targetZ, part.x, part.y, part.z);
                case ROTATION -> ModelPartAnimationContext.createWithProgress(progress,
                        targetX, targetY, targetZ, part.xRot, part.yRot, part.zRot);
            };
            tracker.add(part, type, context);
        } else if (!context.getTargetVector().equals(targetX, targetY, targetZ)) {
            context.retargetWithProgress(progress, targetX, targetY, targetZ);
        }
        context.setProgress(progress);
        context.recalculateCurrentVector();
        apply(part, type, context.getCurrentVector());
    }

    private static void apply(ModelPart part, ModelPartAnimationType type, Vector3f vector) {
        switch (type) {
            case POSITION -> ModelPartAnimator.setPosition(part, vector);
            case ROTATION -> ModelPartAnimator.setRotation(part, vector);
        }
    }

    public static void animateModelPartXPositionBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetX,
            int ticks
    ) {
        animateModelPartPositionBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                targetX,
                modelPart.y,
                modelPart.z,
                ticks
        );
    }

    public static void animateModelPartYPositionBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetY,
            int ticks
    ) {
        animateModelPartPositionBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                modelPart.x,
                targetY,
                modelPart.z,
                ticks
        );
    }

    public static void animateZPositionBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetX,
            int ticks
    ) {
        animateModelPartPositionBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                targetX,
                modelPart.y,
                modelPart.z,
                ticks
        );
    }

    public static void animateModelPartPositionBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetX,
            float targetY,
            float targetZ,
            int ticks
    ) {
        animateModelPartBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                ModelPartAnimationType.POSITION,
                targetX, targetY, targetZ,
                ticks
        );
    }

    public static void animateModelPartXRotationBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetX,
            int ticks
    ) {
        animateModelPartRotationBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                targetX,
                modelPart.yRot,
                modelPart.zRot,
                ticks
        );
    }

    public static void animateModelPartYRotationBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetY,
            int ticks
    ) {
        animateModelPartRotationBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                modelPart.xRot,
                targetY,
                modelPart.zRot,
                ticks
        );
    }

    public static void animateModelPartZRotationBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetZ,
            int ticks
    ) {
        animateModelPartRotationBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                modelPart.yRot,
                modelPart.zRot,
                targetZ,
                ticks
        );
    }

    public static void animateModelPartRotationBasedOnTicks(
            AnimationContextTracker animationContextTracker,
            ModelPart modelPart,
            int currentEntityTick,
            float targetX,
            float targetY,
            float targetZ,
            int ticks
    ) {
        animateModelPartBasedOnTicks(
                animationContextTracker,
                modelPart,
                currentEntityTick,
                ModelPartAnimationType.ROTATION,
                targetX, targetY, targetZ,
                ticks
        );
    }

    private static void animateModelPartBasedOnTicks(
            AnimationContextTracker tracker, ModelPart part, int currentEntityTick,
            ModelPartAnimationType type, float targetX, float targetY, float targetZ, int ticks
    ) {
        var context = tracker.get(part, type);
        if (context == null) {
            context = switch (type) {
                case POSITION -> ModelPartAnimationContext.createWithTicks(currentEntityTick, ticks,
                        targetX, targetY, targetZ, part.x, part.y, part.z);
                case ROTATION -> ModelPartAnimationContext.createWithTicks(currentEntityTick, ticks,
                        targetX, targetY, targetZ, part.xRot, part.yRot, part.zRot);
            };
            tracker.add(part, type, context);
        } else {
            if (context.getCurrentVector().equals(targetX, targetY, targetZ)) {
                apply(part, type, context.getCurrentVector());
                return;
            }
            if (!context.getTargetVector().equals(targetX, targetY, targetZ)) {
                context.retargetWithTicks(currentEntityTick, ticks, targetX, targetY, targetZ);
            }
        }
        context.setCurrentTick(currentEntityTick);
        context.recalculateProgress();
        context.recalculateCurrentVector();
        apply(part, type, context.getCurrentVector());
    }
}
