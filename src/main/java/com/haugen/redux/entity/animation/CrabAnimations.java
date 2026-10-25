package com.haugen.redux.entity.animation;

import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;

import java.util.ArrayList;

public final class CrabAnimations {
    public static final AnimationHolder IDLE = AnimationLoader.INSTANCE.getAnimationHolder(FriendsAndFoes.makeID("crab/idle"));
    public static final AnimationHolder WAVE = AnimationLoader.INSTANCE.getAnimationHolder(FriendsAndFoes.makeID("crab/wave"));
    public static final AnimationHolder DANCE = AnimationLoader.INSTANCE.getAnimationHolder(FriendsAndFoes.makeID("crab/dance"));
    public static final AnimationHolder WALK = AnimationLoader.INSTANCE.getAnimationHolder(FriendsAndFoes.makeID("crab/walk"));
    public static final ArrayList<AnimationHolder> ANIMATIONS = new ArrayList<>() {{
        add(IDLE);
        add(WAVE);
        add(DANCE);
    }};

    private CrabAnimations() {
    }
}