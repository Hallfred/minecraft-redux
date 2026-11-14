package com.haugen.redux.client.entity.animation.animator;

import com.haugen.redux.entity.animation.AnimationChannel;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.animator.Keyframe;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class KeyframeAnimator {
    // ModelPart does not retain its model, so weak keys release old baked models.
    private static final Map<HierarchicalModel<?>, Bindings> BONES = new WeakHashMap<>();
    private static Object boundSnapshot;

    private record BoundChannel(ModelPart part, AnimationChannel.Target target, Keyframe[] keyframes) {}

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
                for (var channel : entry.getValue()) channels.add(new BoundChannel(part, channel.target(), channel.keyframes()));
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
        var snapshot = AnimationLoader.CLIENT.getAnimations();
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
            Keyframe[] keyframes = bound.keyframes();
            if (keyframes.length == 0) continue;
            int i = previousIndex(keyframes, g, speedModifier);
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
            var target = bound.target();

            if (target == AnimationChannel.Target.POSITION) {
                modelPart.offsetPos(vector3f);
            } else if (target == AnimationChannel.Target.ROTATION) {
                modelPart.offsetRotation(vector3f);
            } else if (target == AnimationChannel.Target.SCALE) {
                modelPart.offsetScale(vector3f);
            }
        }
    }

    /** Find the lower interpolation interval without allocating a predicate each frame. */
    private static int previousIndex(Keyframe[] frames, float elapsedSeconds, float speedModifier) {
        int low = 0, high = frames.length;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (elapsedSeconds <= frames[middle].timestamp() * speedModifier) high = middle;
            else low = middle + 1;
        }
        return Math.max(0, low - 1);
    }

    private static float getElapsedSeconds(AnimationDefinition animationDefinition, long l, float speedModifier) {
        float f = (float) l / 1000.0F;
        float duration = animationDefinition.lengthInSeconds() * speedModifier;
        return animationDefinition.looping() && Float.isFinite(duration) && duration > 0 ? f % duration : f;
    }
}
