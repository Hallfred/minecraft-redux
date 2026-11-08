package com.haugen.redux.entity.animation.animator.context;

import com.haugen.redux.entity.animation.AnimationController;
import com.haugen.redux.entity.animation.animator.ModelPartAnimationType;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import java.util.Map;
import java.util.WeakHashMap;

public final class AnimationContextTracker {
    private final AnimationController playback = new AnimationController();

    public AnimationController playback() { return playback; }
    // Server animation timing never needs the model interpolation maps.
    // Values never reference their key, so resource reloads can release old model parts.
    private Map<Object, ModelPartAnimationContext> animationPositionContext;
    private Map<Object, ModelPartAnimationContext> animationRotationContext;

    public KeyframeAnimationContext get(AnimationHolder animationHolder) {
        return playback.context(animationHolder);
    }

    public void add(AnimationHolder animationHolder) {
        playback.register(animationHolder);
    }

    public boolean contains(Object modelPartName, ModelPartAnimationType type) {
        if (type == ModelPartAnimationType.POSITION) {
            return this.animationPositionContext != null && this.animationPositionContext.containsKey(modelPartName);
        } else if (type == ModelPartAnimationType.ROTATION) {
            return this.animationRotationContext != null && this.animationRotationContext.containsKey(modelPartName);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }

    public ModelPartAnimationContext get(Object modelPartName, ModelPartAnimationType type) {
        if (type == ModelPartAnimationType.POSITION) {
            return this.animationPositionContext == null ? null : this.animationPositionContext.get(modelPartName);
        } else if (type == ModelPartAnimationType.ROTATION) {
            return this.animationRotationContext == null ? null : this.animationRotationContext.get(modelPartName);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }

    public void add(Object modelPartName, ModelPartAnimationType type, ModelPartAnimationContext animationContext) {
        if (type == ModelPartAnimationType.POSITION) {
            if (this.animationPositionContext == null) this.animationPositionContext = new WeakHashMap<>();
            this.animationPositionContext.put(modelPartName, animationContext);
        } else if (type == ModelPartAnimationType.ROTATION) {
            if (this.animationRotationContext == null) this.animationRotationContext = new WeakHashMap<>();
            this.animationRotationContext.put(modelPartName, animationContext);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }

    public void remove(Object modelPartName, ModelPartAnimationType type) {
        if (type == ModelPartAnimationType.POSITION) {
            if (this.animationPositionContext != null) this.animationPositionContext.remove(modelPartName);
        } else if (type == ModelPartAnimationType.ROTATION) {
            if (this.animationRotationContext != null) this.animationRotationContext.remove(modelPartName);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }
}
