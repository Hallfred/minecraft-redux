package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereConfig;
import com.haugen.redux.client.atmosphere.BiomeFog;
import com.haugen.redux.client.atmosphere.BiomeAtmosphere;
import com.haugen.redux.client.atmosphere.FogDistanceCurve;
import com.haugen.redux.client.atmosphere.WaterClarity;
import com.haugen.redux.client.atmosphere.SkyHorizon;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class ReduxFogMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;
    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void redux$commonFogColor(Camera camera, float partialTick, ClientLevel level, int distance,
                                             float darkenWorld, CallbackInfo ci) {
        SkyHorizon.beginFrame();
        var fluid = camera.getFluidInCamera();
        if (fluid == FogType.NONE) {
            float mist = BiomeFog.tropicalMist(camera, partialTick);
            fogRed += (0.58F - fogRed) * mist;
            fogGreen += (0.72F - fogGreen) * mist;
            fogBlue += (0.68F - fogBlue) * mist;
            float paleMist = BiomeFog.paleMist(camera, partialTick);
            float gray = fogRed * 0.2126F + fogGreen * 0.7152F + fogBlue * 0.0722F;
            fogRed = Mth.lerp(paleMist, fogRed, gray);
            fogGreen = Mth.lerp(paleMist, fogGreen, gray);
            fogBlue = Mth.lerp(paleMist, fogBlue, gray);
        } else if (fluid == FogType.WATER && redux$enabled(camera, level)) {
            float eyeDepth = WaterClarity.eyeDepth(level, camera);
            float depth = WaterClarity.deepFactor(eyeDepth);
            fogRed *= 1.0F - 0.40F * depth;
            fogGreen *= 1.0F - 0.27F * depth;
            fogBlue *= 1.0F - 0.19F * depth;
        }
        boolean specialVision = camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
        var tint = BiomeAtmosphere.update(level, camera, fluid == FogType.NONE && !specialVision);
        fogRed = Math.min(1, fogRed * tint.x);
        fogGreen = Math.min(1, fogGreen * tint.y);
        fogBlue = Math.min(1, fogBlue * tint.z);
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0F);
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void redux$distanceFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                         boolean thickFog, float partialTick, CallbackInfo ci) {
        redux$applyDistanceFog(camera, mode, renderDistance, thickFog, partialTick);
        BiomeFog.apply(camera, mode, partialTick);
        if (mode == FogRenderer.FogMode.FOG_TERRAIN) SkyHorizon.captureTerrainFog();
    }

    @Unique
    private static void redux$applyDistanceFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                               boolean thickFog, float partialTick) {
        AtmosphereConfig config = AtmosphereConfig.INSTANCE;
        Minecraft client = Minecraft.getInstance();
        FogType fluid = camera.getFluidInCamera();
        if (!redux$enabled(camera, client.level) || (fluid != FogType.NONE && fluid != FogType.WATER) || thickFog) return;
        float rain = client.level.getRainLevel(partialTick);
        float cap = FogDistanceCurve.surfaceDistance(client.level.getTimeOfDay(partialTick), rain,
                config.fogDistance, config.nightFogDistance, config.rainFogDistance);
        // Finish the transition before the last rendered chunks give way to the fog-colored sky.
        if (fluid == FogType.NONE) cap *= 1 + (1 - BiomeAtmosphere.density()) * 0.22F;
        float airEnd = FogDistanceCurve.surfaceEnd(renderDistance, cap);
        if (fluid == FogType.NONE) {
            float end = Math.min(RenderSystem.getShaderFogEnd(), airEnd);
            float start = mode == FogRenderer.FogMode.FOG_SKY ? 0.0F
                    : Math.min(RenderSystem.getShaderFogStart(), end * config.fogStartFraction);
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(end);
            return;
        }

        float eyeDepth = WaterClarity.eyeDepth(client.level, camera);
        float blend = FogDistanceCurve.waterlineBlend(eyeDepth);
        float deep = WaterClarity.deepFactor(eyeDepth);
        // Use a wider underwater fog band at the surface, with the biome's water color throughout.
        float waterlineEnd = Math.min(airEnd, config.underwaterFogDistance * 2.0F);
        float waterEnd = Math.min(RenderSystem.getShaderFogEnd(),
                Math.min(waterlineEnd, config.underwaterFogDistance * (1.0F - 0.62F * deep)));
        float waterStart = waterEnd * config.fogStartFraction * (1.0F - 0.8F * deep);
        float waterlineStart = Math.max(waterStart, waterlineEnd * 0.14F);
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
        RenderSystem.setShaderFogStart(mode == FogRenderer.FogMode.FOG_SKY ? 0.0F : Mth.lerp(blend, waterlineStart, waterStart));
        RenderSystem.setShaderFogEnd(Mth.lerp(blend, waterlineEnd, waterEnd));
    }

    @Unique
    private static boolean redux$enabled(Camera camera, ClientLevel level) {
        var config = AtmosphereConfig.INSTANCE;
        return config.enabled && config.fog && level != null && level.dimension().equals(Level.OVERWORLD)
            && !(camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS)));
    }
}
