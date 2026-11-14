package com.haugen.redux.entity.animation.animator;

import com.haugen.redux.entity.animation.AnimationChannel;
import org.joml.Vector3fc;

public record Keyframe(float timestamp, float preX, float preY, float preZ,
                       float postX, float postY, float postZ, AnimationChannel.Interpolation interpolation) {
    public Keyframe(float timestamp, Vector3fc pre, Vector3fc post, AnimationChannel.Interpolation interpolation) {
        this(timestamp, pre.x(), pre.y(), pre.z(), post.x(), post.y(), post.z(), interpolation);
    }

    /** Codec boundary copies; interpolation reads the immutable scalar components directly. */
    public Vector3fc preTarget() { return new org.joml.Vector3f(preX, preY, preZ); }
    public Vector3fc postTarget() { return new org.joml.Vector3f(postX, postY, postZ); }

    public Keyframe(float f, Vector3fc vector3fc, AnimationChannel.Interpolation interpolation) {
        this(f, vector3fc, vector3fc, interpolation);
    }

}
