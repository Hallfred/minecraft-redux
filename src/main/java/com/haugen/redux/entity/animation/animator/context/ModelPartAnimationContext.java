package com.haugen.redux.entity.animation.animator.context;

import com.haugen.redux.util.animation.AnimationMath;
import org.joml.Vector3f;

public final class ModelPartAnimationContext {
    private int initialTick;
    private int totalTicks;
    private final Vector3f targetVector;
    private int currentTick;
    private final Vector3f currentVector;

    private float progress;

    private ModelPartAnimationContext(
            int initialTick,
            int totalTicks,
            float progress,
            Vector3f targetVector,
            Vector3f currentVector
    ) {
        this(initialTick, totalTicks, progress, targetVector.x, targetVector.y, targetVector.z,
                currentVector.x, currentVector.y, currentVector.z);
    }

    private ModelPartAnimationContext(int initialTick, int totalTicks, float progress,
                                      float targetX, float targetY, float targetZ,
                                      float currentX, float currentY, float currentZ) {
        this.initialTick = initialTick;
        this.totalTicks = totalTicks;
        this.currentTick = initialTick;
        this.progress = progress;
        // Own both vectors so retargeting and interpolation never mutate caller state.
        this.targetVector = new Vector3f(targetX, targetY, targetZ);
        this.currentVector = new Vector3f(currentX, currentY, currentZ);
    }

    public static ModelPartAnimationContext createWithTicks(int initialTick, int totalTicks,
            float targetX, float targetY, float targetZ, float currentX, float currentY, float currentZ) {
        return new ModelPartAnimationContext(initialTick, totalTicks, 0,
                targetX, targetY, targetZ, currentX, currentY, currentZ);
    }

    public static ModelPartAnimationContext createWithProgress(float progress,
            float targetX, float targetY, float targetZ, float currentX, float currentY, float currentZ) {
        return new ModelPartAnimationContext(0, 0, progress,
                targetX, targetY, targetZ, currentX, currentY, currentZ);
    }

    public void retargetWithTicks(int initialTick, int totalTicks, float x, float y, float z) {
        this.initialTick = initialTick;
        this.totalTicks = totalTicks;
        this.currentTick = initialTick;
        this.progress = 0;
        this.targetVector.set(x, y, z);
    }

    public void retargetWithProgress(float progress, float x, float y, float z) {
        this.initialTick = 0;
        this.totalTicks = 0;
        this.currentTick = 0;
        this.progress = progress;
        this.targetVector.set(x, y, z);
    }

    public static ModelPartAnimationContext createWithTicks(
            int initialTick,
            int totalTicks,
            Vector3f targetVector,
            Vector3f currentVector
    ) {
        return new ModelPartAnimationContext(
                initialTick,
                totalTicks,
                0.0F,
                targetVector,
                currentVector
        );
    }

    public static ModelPartAnimationContext createWithProgress(
            float progress,
            Vector3f targetVector,
            Vector3f currentVector
    ) {
        return new ModelPartAnimationContext(
                0,
                0,
                progress,
                targetVector,
                currentVector
        );
    }

    public void setCurrentTick(int currentTick) {
        this.currentTick = currentTick;
    }

    public void recalculateProgress() {
        float progress = (float) (this.currentTick - this.initialTick) / this.totalTicks;
        this.progress = Math.clamp(progress, -1.0f, 1.0f);
    }

    public void setProgress(float progress) {
        this.progress = progress;
    }

    public Vector3f getCurrentVector() {
        return currentVector;
    }

    public Vector3f getTargetVector() {
        return targetVector;
    }

    public void recalculateCurrentVector() {
        this.currentVector.set(
                recalculateCurrentX(),
                recalculateCurrentY(),
                recalculateCurrentZ()
        );
    }

    private float recalculateCurrentX() {
        return this.calculateNewValue(this.currentVector.x(), this.targetVector.x());
    }

    private float recalculateCurrentY() {
        return this.calculateNewValue(this.currentVector.y(), this.targetVector.y());
    }

    private float recalculateCurrentZ() {
        return this.calculateNewValue(this.currentVector.z(), this.targetVector.z());
    }

    private float calculateNewValue(
            double currentValue,
            double targetValue
    ) {
        return AnimationMath.lerp(this.progress, currentValue, targetValue);
    }
}
