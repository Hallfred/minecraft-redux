package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereConfig;
import com.haugen.redux.client.atmosphere.BiomeFog;
import com.haugen.redux.client.atmosphere.FogDistanceCurve;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class ReduxFogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void redux$distanceFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                         boolean thickFog, float partialTick, CallbackInfo ci) {
        redux$applyDistanceFog(camera, mode, renderDistance, thickFog, partialTick);
        BiomeFog.apply(camera, mode, renderDistance, partialTick);
    }

    @Unique
    private static void redux$applyDistanceFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                               boolean thickFog, float partialTick) {
        AtmosphereConfig config = AtmosphereConfig.INSTANCE;
        Minecraft client = Minecraft.getInstance();
        FogType fluid = camera.getFluidInCamera();
        if (!config.enabled || !config.fog || client.level == null
            || !client.level.dimension().equals(Level.OVERWORLD)
            || (fluid != FogType.NONE && fluid != FogType.WATER) || thickFog) return;
        if (camera.getEntity() instanceof LivingEntity living
            && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return;
        float rain = client.level.getRainLevel(partialTick);
        boolean underwater = fluid == FogType.WATER;
        float cap = underwater ? config.underwaterFogDistance
            : FogDistanceCurve.surfaceDistance(client.level.getTimeOfDay(partialTick), rain,
                config.fogDistance, config.nightFogDistance, config.rainFogDistance);
        // Keep vanilla's shorter visibility limits, including water adaptation and biome limits.
        float end = Math.min(RenderSystem.getShaderFogEnd(), Math.min(renderDistance, cap));
        float start = mode == FogRenderer.FogMode.FOG_SKY ? 0.0F
            : underwater ? end * config.fogStartFraction
            : Math.min(RenderSystem.getShaderFogStart(), end * config.fogStartFraction);
        RenderSystem.setShaderFogStart(start);
        RenderSystem.setShaderFogEnd(end);
    }
}
