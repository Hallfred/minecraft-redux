package com.haugen.redux.client.atmosphere;

import com.haugen.redux.client.ThemedBiomeEffects;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.util.Mth;

/** Applied after the global atmosphere cap so the two fog systems have a defined order. */
public final class BiomeFog {
    private BiomeFog() {}

    private static boolean applies(Camera camera) {
        var client = Minecraft.getInstance();
        return client.level != null && client.player != null && camera.getFluidInCamera() == FogType.NONE
                && !client.player.isSpectator() && !(camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS)));
    }

    public static float tropicalMist(Camera camera, float partialTick) {
        return applies(camera) ? ThemedBiomeEffects.tropicalMist(partialTick) : 0;
    }

    public static float paleMist(Camera camera, float partialTick) {
        var config = AtmosphereConfig.INSTANCE;
        return config.enabled && config.fog && applies(camera) ? ThemedBiomeEffects.paleGardenMist(partialTick) : 0;
    }

    public static void apply(Camera camera, FogRenderer.FogMode mode, float partialTick) {
        if (mode != FogRenderer.FogMode.FOG_TERRAIN) return;
        limitDistance(tropicalMist(camera, partialTick), 70, 0.15F);
        limitDistance(paleMist(camera, partialTick), 24, 0.08F);
    }

    private static void limitDistance(float mist, float maxEnd, float startFraction) {
        if (mist <= 0) return;
        float start = RenderSystem.getShaderFogStart();
        float end = RenderSystem.getShaderFogEnd();
        float cappedEnd = Math.min(end, maxEnd);
        RenderSystem.setShaderFogStart(Mth.lerp(mist, start, Math.min(start, cappedEnd * startFraction)));
        RenderSystem.setShaderFogEnd(Mth.lerp(mist, end, cappedEnd));
    }
}
