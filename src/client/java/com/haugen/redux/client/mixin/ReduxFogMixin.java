package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class ReduxFogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void redux$distanceFog(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                         boolean thickFog, float partialTick, CallbackInfo ci) {
        AtmosphereConfig config = AtmosphereConfig.INSTANCE;
        Minecraft client = Minecraft.getInstance();
        if (!config.enabled || !config.fog || client.level == null
            || !client.level.dimension().equals(Level.OVERWORLD)
            || camera.getFluidInCamera() != FogType.NONE || thickFog) return;
        if (camera.getEntity() instanceof LivingEntity living
            && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return;
        float rain = client.level.getRainLevel(partialTick);
        float cap = config.fogDistance + rain * (config.rainFogDistance - config.fogDistance);
        // Never reveal terrain beyond vanilla's available distance or weaken environmental fog.
        float end = Math.min(RenderSystem.getShaderFogEnd(), Math.min(renderDistance, cap));
        float start = mode == FogRenderer.FogMode.FOG_SKY ? 0.0F
            : Math.min(RenderSystem.getShaderFogStart(), end * config.fogStartFraction);
        RenderSystem.setShaderFogStart(start);
        RenderSystem.setShaderFogEnd(end);
    }
}
