package com.haugen.redux.client.atmosphere;

import com.haugen.redux.content.biome.BiomeEnvironment;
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

    public static void apply(Camera camera, FogRenderer.FogMode mode, float distance, float partialTick) {
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || camera.getFluidInCamera() != FogType.NONE
                || client.player.isSpectator() || client.player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                || client.player.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)) return;
        var biome = client.level.getBiome(camera.getBlockPosition());
        boolean golden = BiomeEnvironment.goldenHaze(client.level, biome);
        float mist = ThemedBiomeEffects.tropicalMist(partialTick);
        if (mist > 0 && mode == FogRenderer.FogMode.FOG_TERRAIN) {
            float end = Math.min(RenderSystem.getShaderFogEnd(), 70);
            RenderSystem.setShaderFogStart(Mth.lerp(mist, RenderSystem.getShaderFogStart(), Math.min(RenderSystem.getShaderFogStart(), end * 0.15F)));
            RenderSystem.setShaderFogEnd(Mth.lerp(mist, RenderSystem.getShaderFogEnd(), end));
        }
        if (mist > 0) {
            float[] color = RenderSystem.getShaderFogColor();
            RenderSystem.setShaderFogColor(Mth.lerp(mist, color[0], 0.58F), Mth.lerp(mist, color[1], 0.72F), Mth.lerp(mist, color[2], 0.68F));
        }
        if (golden) {
            float end = Math.min(RenderSystem.getShaderFogEnd(), Math.clamp(distance * 0.9F, 128, 224));
            RenderSystem.setShaderFogStart(Math.min(RenderSystem.getShaderFogStart(), end * 0.55F));
            RenderSystem.setShaderFogEnd(end);
            float[] color = RenderSystem.getShaderFogColor();
            RenderSystem.setShaderFogColor(color[0] * 0.85F + 0.85F * 0.15F,
                    color[1] * 0.85F + 0.72F * 0.15F, color[2] * 0.85F + 0.50F * 0.15F);
        }
    }
}
