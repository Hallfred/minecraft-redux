package com.haugen.redux.entity.animation.animator.context;

import com.haugen.redux.entity.animation.animator.ModelPartAnimationType;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public final class AnimationContextTracker {
    private final Map<ResourceLocation, KeyframeAnimationContext> animationKeyframeContext = new HashMap<>();
    private final Map<String, ModelPartAnimationContext> animationPositionContext = new HashMap<>();
    private final Map<String, ModelPartAnimationContext> animationRotationContext = new HashMap<>();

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

    public boolean contains(String modelPartName, ModelPartAnimationType type) {
        if (type == ModelPartAnimationType.POSITION) {
            return this.animationPositionContext.containsKey(modelPartName);
        } else if (type == ModelPartAnimationType.ROTATION) {
            return this.animationRotationContext.containsKey(modelPartName);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }

    public ModelPartAnimationContext get(String modelPartName, ModelPartAnimationType type) {
        if (type == ModelPartAnimationType.POSITION) {
            return this.animationPositionContext.get(modelPartName);
        } else if (type == ModelPartAnimationType.ROTATION) {
            return this.animationRotationContext.get(modelPartName);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }

    public void add(String modelPartName, ModelPartAnimationType type, ModelPartAnimationContext animationContext) {
        if (type == ModelPartAnimationType.POSITION) {
            this.animationPositionContext.put(modelPartName, animationContext);
        } else if (type == ModelPartAnimationType.ROTATION) {
            this.animationRotationContext.put(modelPartName, animationContext);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }

    public void remove(String modelPartName, ModelPartAnimationType type) {
        if (type == ModelPartAnimationType.POSITION) {
            this.animationPositionContext.remove(modelPartName);
        } else if (type == ModelPartAnimationType.ROTATION) {
            this.animationRotationContext.remove(modelPartName);
        } else {
            throw new RuntimeException(String.format("Invalid animation type '%s.'", type));
        }
    }
}
