package com.haugen.redux.entity.animation.animator.context;

import com.haugen.redux.entity.animation.animator.ModelPartAnimationType;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class AnimationContextTracker {
    private final Map<ResourceLocation, KeyframeAnimationContext> animationKeyframeContext = new HashMap<>();
    // Server animation timing never needs the model interpolation maps.
    // Values never reference their key, so resource reloads can release old model parts.
    private Map<Object, ModelPartAnimationContext> animationPositionContext;
    private Map<Object, ModelPartAnimationContext> animationRotationContext;

    public KeyframeAnimationContext get(AnimationHolder animationHolder) {
        // The resource key is stable before sync, across reloads and when a
        // definition is temporarily absent. Its display name is not.
        var animationKey = animationHolder.key();
        KeyframeAnimationContext keyframeAnimationContext = this.animationKeyframeContext.get(animationKey);

        if (keyframeAnimationContext == null) {
            throw new RuntimeException(String.format("Keyframe animation '%s' is not added.", animationKey));
        }

        return keyframeAnimationContext;
    }

    public void add(AnimationHolder animationHolder) {
        this.animationKeyframeContext.put(animationHolder.key(), new KeyframeAnimationContext());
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
