package com.haugen.redux.entity.animation.animator.loader.json;

import com.haugen.redux.entity.animation.AnimationDefinition;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Holds a single {@link AnimationDefinition} loaded from resource packs. Objects of this class will be automatically updated with new
 * {@link AnimationDefinition}s on reload.
 * Animation loading related code is based on NeoForge code
 *
 * @author NeoForge team
 * <a href="https://github.com/neoforged/NeoForge/tree/1.21.x/src/main/java/net/neoforged/neoforge/client/entity/animation">https://github.com/neoforged/NeoForge/tree/1.21.x/src/main/java/net/neoforged/neoforge/client/entity/animation</a>
 */
public final class AnimationHolder {
    public static final AnimationDefinition EMPTY_ANIMATION = new AnimationDefinition("empty", 0f, false, Map.of());

    private final ResourceLocation key;

    AnimationHolder(ResourceLocation key) {
        this.key = key;
    }

    /**
     * Gets the key associated with this animation.
     */
    public ResourceLocation key() {
        return key;
    }

    /**
     * Gets the currently loaded animation. If the animation has not been loaded, returns {@link #EMPTY_ANIMATION}.
     */
    public AnimationDefinition get(AnimationLoader catalog) {
        final var result = getOrNull(catalog);
        return result == null ? EMPTY_ANIMATION : result;
    }

    /**
     * Gets the currently loaded animation or null if it has not been loaded.
     */
    @Nullable
    public AnimationDefinition getOrNull(AnimationLoader catalog) {
        return catalog.getAnimation(key);
    }

    /**
     * Returns whether the animation has been loaded.
     */
    public boolean isBound(AnimationLoader catalog) {
        return getOrNull(catalog) != null;
    }
}
