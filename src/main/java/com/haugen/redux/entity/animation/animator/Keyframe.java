package com.haugen.redux.entity.animation.animator;

import com.haugen.redux.entity.animation.AnimationChannel;
import org.joml.Vector3fc;

public record Keyframe(float timestamp, Vector3fc preTarget, Vector3fc postTarget,
                       AnimationChannel.Interpolation interpolation) {
    public Keyframe(float f, Vector3fc vector3fc, AnimationChannel.Interpolation interpolation) {
        this(f, vector3fc, vector3fc, interpolation);
    }

    /** Same lower-bound interval as vanilla's binarySearch, without a capturing predicate. */
    public static int previousIndex(Keyframe[] frames, float elapsedSeconds, float speedModifier) {
        int low = 0;
        int high = frames.length;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (elapsedSeconds <= frames[middle].timestamp() * speedModifier) high = middle;
            else low = middle + 1;
        }
        return Math.max(0, low - 1);
    }
}
