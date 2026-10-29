package com.haugen.redux.entity.animation;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;

import java.util.ArrayList;

public final class MaulerAnimations {
    public static final AnimationHolder IDLE = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("mauler/idle"));
    public static final AnimationHolder WALK = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("mauler/walk"));
    public static final AnimationHolder RUN = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("mauler/run"));
    public static final AnimationHolder SNAP = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("mauler/snap"));
    public static final ArrayList<AnimationHolder> TRACKED_ANIMATIONS = new ArrayList<>() {{
        add(IDLE);
    }};

    private MaulerAnimations() {
    }
}
