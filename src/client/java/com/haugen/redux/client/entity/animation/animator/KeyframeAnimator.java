package com.haugen.redux.client.entity.animation.animator;

import com.haugen.redux.entity.animation.AnimationChannel;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.animator.Keyframe;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.HashMap;
import java.util.WeakHashMap;

public final class KeyframeAnimator {
    // ModelPart does not retain its model, so weak keys release old baked models.
    private static final Map<HierarchicalModel<?>, Map<String, Optional<ModelPart>>> BONES = new WeakHashMap<>();
    private static Object boundSnapshot;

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
        var bones = BONES.computeIfAbsent(model, ignored -> new HashMap<>());

        for (Map.Entry<String, List<AnimationChannel>> entry : animationDefinition.boneAnimations().entrySet()) {

            Optional<ModelPart> optional = bones.computeIfAbsent(entry.getKey(), model::getAnyDescendantWithName);

            List<AnimationChannel> channels = entry.getValue();

            optional.ifPresent(modelPart -> channels.forEach(animationChannel -> {
                Keyframe[] keyframes = animationChannel.keyframes();
                if (keyframes.length == 0) return;
                int i = Math.max(0, Mth.binarySearch(0, keyframes.length, ix -> g <= keyframes[ix].timestamp() * speedModifier) - 1);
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
            }));
        }
    }

    // TODO rework this whole thing later for baking

    private static float getElapsedSeconds(AnimationDefinition animationDefinition, long l, float speedModifier) {
        float f = (float) l / 1000.0F;
        float duration = animationDefinition.lengthInSeconds() * speedModifier;
        return animationDefinition.looping() && Float.isFinite(duration) && duration > 0 ? f % duration : f;
    }
}
