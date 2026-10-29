package com.haugen.redux.entity.animation;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;

import java.util.ArrayList;

public final class CopperGolemAnimations {
    public static final AnimationHolder IDLE = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("copper_golem/idle"));
    public static final AnimationHolder WALK = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("copper_golem/walk"));
    public static final AnimationHolder SPIN_HEAD = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("copper_golem/spin_head"));
    public static final AnimationHolder PRESS_BUTTON_UP = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("copper_golem/press_button_up"));
    public static final AnimationHolder PRESS_BUTTON_DOWN = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("copper_golem/press_button_down"));
    public static final ArrayList<AnimationHolder> TRACKED_ANIMATIONS = new ArrayList<>() {{
        add(IDLE);
        add(SPIN_HEAD);
        add(PRESS_BUTTON_UP);
        add(PRESS_BUTTON_DOWN);
    }};
}
