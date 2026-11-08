package com.haugen.redux.entity.animation;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import java.util.List;

public final class CrabAnimations {
    public static final AnimationHolder IDLE = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("crab/idle"));
    public static final AnimationHolder WAVE = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("crab/wave"));
    public static final AnimationHolder DANCE = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("crab/dance"));
    public static final AnimationHolder WALK = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("crab/walk"));
    public static final List<AnimationHolder> ANIMATIONS = List.of(IDLE, WAVE, DANCE);

    private CrabAnimations() {
    }
}