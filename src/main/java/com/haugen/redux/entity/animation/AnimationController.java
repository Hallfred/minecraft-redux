package com.haugen.redux.entity.animation;

import com.haugen.redux.entity.animation.animator.context.KeyframeAnimationContext;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** Owns playback transitions. Auxiliary channels can run independently of an exclusive pose channel. */
public final class AnimationController {
    private final Map<ResourceLocation, KeyframeAnimationContext> contexts = new HashMap<>();

    public void register(AnimationHolder animation) {
        contexts.computeIfAbsent(animation.key(), ignored -> new KeyframeAnimationContext());
    }

    public KeyframeAnimationContext context(AnimationHolder animation) {
        var context = contexts.get(animation.key());
        if (context == null) throw new IllegalArgumentException("Untracked animation: " + animation.key());
        return context;
    }

    public void start(AnimationHolder animation, int tick) {
        context(animation).start(tick);
    }

    public boolean select(Collection<AnimationHolder> channel, AnimationHolder selected, int tick) {
        if (context(selected).isRunning()) return false;
        for (var animation : channel) {
            if (!animation.key().equals(selected.key())) context(animation).stop();
        }
        start(selected, tick);
        return true;
    }

    public void stop(AnimationHolder animation) {
        context(animation).stop();
    }

    public void stopAll() {
        contexts.values().forEach(KeyframeAnimationContext::stop);
    }
}
