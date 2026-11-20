package com.haugen.redux.client.atmosphere;

import com.haugen.redux.client.ThemedBiomeEffects;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.util.Mth;

/** Applied after the global atmosphere cap so the two fog systems have a defined order. */
public final class BiomeFog {
    private BiomeFog() {}

    public static float mist(Camera camera, float partialTick) {
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || camera.getFluidInCamera() != FogType.NONE
                || client.player.isSpectator() || client.player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                || client.player.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)) return 0;
        return ThemedBiomeEffects.tropicalMist(partialTick);
    }

    public static void apply(Camera camera, FogRenderer.FogMode mode, float distance, float partialTick) {
        float mist = mist(camera, partialTick);
        if (mist > 0 && mode == FogRenderer.FogMode.FOG_TERRAIN) {
            float end = Math.min(RenderSystem.getShaderFogEnd(), 70);
            RenderSystem.setShaderFogStart(Mth.lerp(mist, RenderSystem.getShaderFogStart(), Math.min(RenderSystem.getShaderFogStart(), end * 0.15F)));
            RenderSystem.setShaderFogEnd(Mth.lerp(mist, RenderSystem.getShaderFogEnd(), end));
        }
    }
}
