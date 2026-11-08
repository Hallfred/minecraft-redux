package com.haugen.redux.entity.animation.animator.context;

import com.haugen.redux.entity.animation.AnimationState;

public final class KeyframeAnimationContext {
    private final AnimationState animationState;
    private int initialTick;
    private int currentTick;

    public KeyframeAnimationContext() {
        this.initialTick = 0;
        this.currentTick = 0;
        this.animationState = new AnimationState();
    }

    public void start(int initialTick) {
        this.initialTick = initialTick;
        this.currentTick = initialTick;
        animationState.start(initialTick);
    }

    public void stop() {
        animationState.stop();
        initialTick = 0;
        currentTick = 0;
    }

    public void setCurrentTick(int currentTick) {
        this.currentTick = currentTick;
    }

    public boolean isRunning() {
        return animationState.isStarted();
    }

    public boolean isAtLastKeyframe(int totalTicks) {
        return isRunning() && (long) currentTick - initialTick >= totalTicks - 1L;
    }

    public AnimationState getAnimationState() {
        return this.animationState;
    }

}
