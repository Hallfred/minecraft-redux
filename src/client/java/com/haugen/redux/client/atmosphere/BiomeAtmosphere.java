package com.haugen.redux.client.atmosphere;

import com.google.gson.JsonParser;
import com.haugen.redux.MinecraftRedux;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import org.joml.Vector3f;
import net.minecraft.world.level.biome.Biome;

public final class BiomeAtmosphere {
    private record Profile(ResourceLocation id, TagKey<Biome> tag, float red, float green, float blue, float density) {}
    private static final Profile TEMPERATE = new Profile(null, null, 1, 1, 1, 1);
    private static List<Profile> profiles = List.of();
    private static final Vector3f TINT = new Vector3f(1);
    private static float density = 1;
    private static ClientLevel previousWorld;
    private static long previousFrame, sampledTick;
    private static BlockPos sampledPosition;
    private static Profile target = TEMPERATE;

    static void reload(ResourceManager resources) {
        List<Profile> loaded = new ArrayList<>();
        try (var reader = resources.openAsReader(MinecraftRedux.id("atmosphere/biomes.json"))) {
            for (var value : JsonParser.parseReader(reader).getAsJsonArray()) {
                var object = value.getAsJsonObject();
                var tint = object.getAsJsonArray("fogTint");
                String selector = object.get("selector").getAsString();
                boolean tagged = selector.startsWith("#");
                var id = ResourceLocation.parse(tagged ? selector.substring(1) : selector);
                var tag = tagged ? TagKey.create(Registries.BIOME, id) : null;
                loaded.add(new Profile(id, tag, bounded(tint.get(0).getAsFloat(), 0.5F, 1.5F),
                        bounded(tint.get(1).getAsFloat(), 0.5F, 1.5F), bounded(tint.get(2).getAsFloat(), 0.5F, 1.5F),
                        bounded(object.get("density").getAsFloat(), 0.4F, 2.0F)));
            }
        } catch (IOException | RuntimeException failure) {
            MinecraftRedux.LOGGER.warn("Could not load biome atmosphere profiles", failure);
            loaded.clear();
        }
        profiles = List.copyOf(loaded);
        clear();
    }

    private static float bounded(float value, float min, float max) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite atmosphere profile");
        return Math.clamp(value, min, max);
    }

    public static Vector3f update(ClientLevel world, Camera camera, boolean air) {
        var config = AtmosphereConfig.INSTANCE;
        if (!air || !config.enabled || !config.fog || config.referenceMode || !config.biomeAtmosphere) {
            clear();
            return TINT;
        }

        var position = camera.getBlockPosition();
        long tick = world.getGameTime();
        if (world != previousWorld || sampledTick != tick || !position.equals(sampledPosition)) {
            target = profile(world, position);
            sampledTick = tick;
            sampledPosition = position.immutable();
        }
        long now = System.nanoTime();
        float blend = world != previousWorld ? 1 : (float) -Math.expm1(-(now - previousFrame) * 1.5e-9);
        previousWorld = world;
        previousFrame = now;
        TINT.add((target.red - TINT.x) * blend, (target.green - TINT.y) * blend, (target.blue - TINT.z) * blend);
        density += (target.density - density) * blend;
        return TINT;
    }

    private static Profile profile(ClientLevel world, BlockPos position) {
        var biome = world.getBiome(position);
        var dimension = world.dimension().location();
        var biomeId = biome.unwrapKey().map(key -> key.location()).orElse(null);
        for (Profile profile : profiles) {
            if (profile.tag != null ? biome.is(profile.tag) : profile.id.equals(dimension) || profile.id.equals(biomeId)) {
                return profile;
            }
        }
        return TEMPERATE;
    }

    public static float density() { return density; }

    static void clear() {
        previousWorld = null;
        sampledPosition = null;
        target = TEMPERATE;
        TINT.set(1);
        density = 1;
    }

    private BiomeAtmosphere() {}
}
