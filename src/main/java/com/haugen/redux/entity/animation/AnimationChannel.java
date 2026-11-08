package com.haugen.redux.entity.animation;

import com.haugen.redux.entity.animation.animator.Keyframe;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public record AnimationChannel(Target target, Keyframe... keyframes) {
    public AnimationChannel { keyframes = keyframes.clone(); }

    @Override public Keyframe[] keyframes() { return keyframes.clone(); }

    public enum Target {
        POSITION,
        ROTATION,
        SCALE
    }

    public interface Interpolation {
        Vector3f apply(Vector3f vector3f, float f, Keyframe[] keyframes, int i, int j, float g);
    }

    public static class Interpolations {
        public static final AnimationChannel.Interpolation LINEAR = (vector3f, f, keyframes, i, j, g) -> {
            var a = keyframes[i];
            var b = keyframes[j];
            return vector3f.set(org.joml.Math.fma(b.preX() - a.postX(), f, a.postX()),
                    org.joml.Math.fma(b.preY() - a.postY(), f, a.postY()),
                    org.joml.Math.fma(b.preZ() - a.postZ(), f, a.postZ())).mul(g);
        };
        public static final AnimationChannel.Interpolation CATMULLROM = (vector3f, f, keyframes, i, j, g) -> {
            var a = keyframes[Math.max(0, i - 1)];
            var b = keyframes[i];
            var c = keyframes[j];
            var d = keyframes[Math.min(keyframes.length - 1, j + 1)];
            vector3f.set(Mth.catmullrom(f, a.postX(), b.postX(), c.postX(), d.postX()) * g,
                    Mth.catmullrom(f, a.postY(), b.postY(), c.postY(), d.postY()) * g,
                    Mth.catmullrom(f, a.postZ(), b.postZ(), c.postZ(), d.postZ()) * g);
            return vector3f;
        };
    }
}
