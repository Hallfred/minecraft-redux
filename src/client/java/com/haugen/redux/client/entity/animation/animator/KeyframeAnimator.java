package com.haugen.redux.client.entity.animation.animator;

import com.haugen.redux.entity.animation.AnimationChannel;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.animator.Keyframe;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.HashMap;
import java.util.WeakHashMap;

public final class KeyframeAnimator {
    // ModelPart does not retain its model, so weak keys release old baked models.
    private static final Map<HierarchicalModel<?>, Bindings> BONES = new WeakHashMap<>();
    private static Object boundSnapshot;

    private record BoundChannel(ModelPart part, AnimationChannel channel) {}

    private static final class Bindings {
        final Map<String, ModelPart> bones = new HashMap<>();
        final Map<AnimationDefinition, BoundChannel[]> animations = new IdentityHashMap<>();

        BoundChannel[] bind(HierarchicalModel<?> model, AnimationDefinition animation) {
            BoundChannel[] bound = animations.get(animation);
            if (bound != null) return bound;
            var channels = new ArrayList<BoundChannel>();
            for (var entry : animation.boneAnimations().entrySet()) {
                String name = entry.getKey();
                if (!bones.containsKey(name)) bones.put(name, model.getAnyDescendantWithName(name).orElse(null));
                ModelPart part = bones.get(name);
                if (part == null) continue;
                for (var channel : entry.getValue()) channels.add(new BoundChannel(part, channel));
            }
            bound = channels.toArray(BoundChannel[]::new);
            animations.put(animation, bound);
            return bound;
        }
    }

    public static void clearBindings() {
        BONES.clear();
        boundSnapshot = null;
    }
    public static void animateKeyframe(

            HierarchicalModel<?> model,

            AnimationDefinition animationDefinition,
            long runningTime,
            float scale,
            Vector3f vector3f,
            float speedModifier
    ) {
        if (!Float.isFinite(speedModifier) || speedModifier <= 0 || !Float.isFinite(scale)) return;
        var snapshot = com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader.CLIENT.getAnimations();
        if (snapshot != boundSnapshot) {
            BONES.clear();
            boundSnapshot = snapshot;
        }
        float g = getElapsedSeconds(animationDefinition, runningTime, speedModifier);
        var bindings = BONES.get(model);
        if (bindings == null) {
            bindings = new Bindings();
            BONES.put(model, bindings);
        }
        for (var bound : bindings.bind(model, animationDefinition)) {
            ModelPart modelPart = bound.part();
            AnimationChannel animationChannel = bound.channel();
            Keyframe[] keyframes = animationChannel.keyframes();
            if (keyframes.length == 0) continue;
            int i = Keyframe.previousIndex(keyframes, g, speedModifier);
            int j = Math.min(keyframes.length - 1, i + 1);

            Keyframe keyframe = keyframes[i];
            Keyframe keyframe2 = keyframes[j];
            float h = g - keyframe.timestamp() * speedModifier;
            float k;

            if (j != i) {
                k = Mth.clamp(h / ((keyframe2.timestamp() - keyframe.timestamp()) * speedModifier), 0.0F, 1.0F);
            } else {
                k = 0.0F;
            }

            keyframe2.interpolation().apply(vector3f, k, keyframes, i, j, scale);
            var target = animationChannel.target();

            if (target == AnimationChannel.Target.POSITION) {
                modelPart.offsetPos(vector3f);
            } else if (target == AnimationChannel.Target.ROTATION) {
                modelPart.offsetRotation(vector3f);
            } else if (target == AnimationChannel.Target.SCALE) {
                modelPart.offsetScale(vector3f);
            }
        }
    }

    private static float getElapsedSeconds(AnimationDefinition animationDefinition, long l, float speedModifier) {
        float f = (float) l / 1000.0F;
        float duration = animationDefinition.lengthInSeconds() * speedModifier;
        return animationDefinition.looping() && Float.isFinite(duration) && duration > 0 ? f % duration : f;
    }
}
