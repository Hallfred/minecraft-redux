package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.material.FogType;

final class HeatHaze {
    private static final ResourceKey<net.minecraft.world.level.biome.Biome> SANDSTONE_VALLEY =
            ResourceKey.create(Registries.BIOME, MinecraftRedux.id("sandstone_valley"));
    private long previousFrame;
    private float strength;

    float update(WorldRenderContext context) {
        var world = context.world();
        var camera = context.camera();
        if (!AtmosphereConfig.INSTANCE.heatHaze || !world.dimension().equals(Level.OVERWORLD)
                || camera.getFluidInCamera() != FogType.NONE
                || camera.getEntity() instanceof LivingEntity living
                    && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            clear();
            return 0;
        }
        float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
        float sunlight = Math.clamp(((float) Math.cos(world.getTimeOfDay(partialTick) * Math.PI * 2) - 0.12F) / 0.72F, 0, 1);
        float target = sunlight * (1 - world.getRainLevel(partialTick));
        var pos = camera.getBlockPosition();
        if (target > 0 && world.canSeeSky(pos)) {
            var biome = world.getBiome(pos);
            if (!(biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(ReduxBiomes.SCORCHED_DUNES)
                    || biome.is(SANDSTONE_VALLEY))) target = 0;
        } else {
            target = 0;
        }
        long now = System.nanoTime();
        float elapsed = previousFrame == 0 ? 0.05F : Math.min((now - previousFrame) * 1.0e-9F, 0.25F);
        previousFrame = now;
        strength += (target - strength) * (1 - (float) Math.exp(-elapsed * 3.0F));
        return strength < 0.005F ? 0 : strength;
    }

    void clear() {
        strength = 0;
        previousFrame = 0;
    }
}
