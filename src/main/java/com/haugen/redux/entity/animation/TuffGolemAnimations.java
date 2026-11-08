package com.haugen.redux.entity.animation;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import java.util.List;

public final class TuffGolemAnimations {
    public static final AnimationHolder SHOW_ITEM = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/show_item"));
    public static final AnimationHolder HIDE_ITEM = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/hide_item"));
    public static final AnimationHolder SLEEP = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/sleep"));
    public static final AnimationHolder SLEEP_WITH_ITEM = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/sleep_with_item"));
    public static final AnimationHolder WAKE = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/wake"));
    public static final AnimationHolder WAKE_WITH_ITEM = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/wake_with_item"));
    public static final AnimationHolder WAKE_AND_SHOW_ITEM = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/wake_and_show_item"));
    public static final AnimationHolder WAKE_AND_HIDE_ITEM = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/wake_and_hide_item"));
    public static final AnimationHolder WALK = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/walk"));
    public static final AnimationHolder WALK_WITH_ITEM = AnimationLoader.INSTANCE.getAnimationHolder(MinecraftRedux.id("tuff_golem/walk_with_item"));
    public static final List<AnimationHolder> ANIMATIONS = List.of(SHOW_ITEM, HIDE_ITEM, SLEEP, SLEEP_WITH_ITEM, WAKE, WAKE_WITH_ITEM, WAKE_AND_SHOW_ITEM, WAKE_AND_HIDE_ITEM);

    private TuffGolemAnimations() {
    }
}