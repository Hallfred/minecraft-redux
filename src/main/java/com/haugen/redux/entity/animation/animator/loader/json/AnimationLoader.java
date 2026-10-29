package com.haugen.redux.entity.animation.animator.loader.json;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Atomically published animation snapshots, separate for each logical side.
 * Animation loading adapted from the NeoForge team:
 * https://github.com/neoforged/NeoForge/tree/1.21.x/src/main/java/net/neoforged/neoforge/client/entity/animation
 */
public final class AnimationLoader extends SimpleJsonResourceReloadListener {
    public static final int MAX_ANIMATIONS = 512;
    public static final AnimationLoader INSTANCE = new AnimationLoader();
    public static final AnimationLoader CLIENT = new AnimationLoader();
    private static volatile Thread clientThread;
    private volatile Map<ResourceLocation, AnimationDefinition> animations = Map.of();

    private AnimationLoader() {
        super(new Gson(), "animations/entity");
    }

    /** Common entity animation holders also serve models in an integrated server. */
    public static void registerClientThread() {
        clientThread = Thread.currentThread();
    }

    static AnimationLoader current() {
        return Thread.currentThread() == clientThread ? CLIENT : INSTANCE;
    }

    public Map<ResourceLocation, AnimationDefinition> getAnimations() {
        return animations;
    }

    @Nullable
    public AnimationDefinition getAnimation(ResourceLocation key) {
        return animations.get(key);
    }

    public AnimationHolder getAnimationHolder(ResourceLocation key) {
        return new AnimationHolder(key);
    }

    public void clear() {
        animations = Map.of();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> json, ResourceManager resources, ProfilerFiller profiler) {
        if (json.size() > MAX_ANIMATIONS) throw new IllegalArgumentException("Too many entity animations");
        Map<ResourceLocation, AnimationDefinition> parsed = new HashMap<>();
        json.forEach((id, value) -> parsed.put(id, AnimationParser.CODEC.parse(JsonOps.INSTANCE, value)
                .getOrThrow(error -> new IllegalArgumentException("Invalid animation " + id + ": " + error))));
        apply(parsed);
    }

    public void apply(Map<ResourceLocation, AnimationDefinition> definitions) {
        if (definitions.size() > MAX_ANIMATIONS) throw new IllegalArgumentException("Too many entity animations");
        Map<ResourceLocation, AnimationDefinition> snapshot = new HashMap<>();
        definitions.forEach((id, definition) -> {
            String path = id.getPath();
            snapshot.put(id, new AnimationDefinition(path.substring(path.lastIndexOf('/') + 1),
                    definition.lengthInSeconds(), definition.looping(), definition.boneAnimations()));
        });
        animations = Map.copyOf(snapshot);
        MinecraftRedux.LOGGER.info("Loaded {} entity animations", snapshot.size());
    }
}
