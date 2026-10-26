package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
public abstract class ReduxSkyMixin {
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getSunriseColor(FF)[F"))
    private float[] redux$foggedSunset(DimensionSpecialEffects effects, float timeOfDay, float partialTick,
                                      Matrix4f viewMatrix, Matrix4f projectionMatrix, float skyPartialTick,
                                      Camera camera, boolean thickFog, Runnable setupFog) {
        AtmosphereConfig config = AtmosphereConfig.INSTANCE;
        Minecraft client = Minecraft.getInstance();
        if (config.enabled && config.fog && client.level != null
            && client.level.dimension().equals(Level.OVERWORLD)
            && camera.getFluidInCamera() == FogType.NONE && !thickFog
            && !(camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS)))) {
            // This unfogged overlay otherwise outlines terrain even beyond the fog end.
            // FogRenderer still supplies vanilla's directional sunrise/sunset tint.
            return null;
        }
        return effects.getSunriseColor(timeOfDay, partialTick);
    }
}
