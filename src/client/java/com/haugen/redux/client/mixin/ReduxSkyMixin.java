package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereConfig;
import com.haugen.redux.client.atmosphere.SkyHorizon;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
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
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", ordinal = 0, target =
        "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"))
    private void redux$blendHorizon(VertexBuffer buffer, Matrix4f modelView, Matrix4f projection, ShaderInstance vanilla,
                                   Matrix4f view, Matrix4f skyProjection, float tick, Camera camera, boolean foggy, Runnable setupFog) {
        var shader = camera.getFluidInCamera() == FogType.NONE && SkyHorizon.applies(camera) ? SkyHorizon.sky() : null;
        if (shader != null) SkyHorizon.captureBackdrop(view);
        buffer.drawWithShader(modelView, projection, shader == null ? vanilla : shader);
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", ordinal = 1, target =
        "Lcom/mojang/blaze3d/systems/RenderSystem;setShader(Ljava/util/function/Supplier;)V"))
    private void redux$clipSunAndMoon(Supplier<ShaderInstance> vanilla, Matrix4f view, Matrix4f projection,
                                     float tick, Camera camera, boolean foggy, Runnable setupFog) {
        var shader = SkyHorizon.applies(camera) ? SkyHorizon.celestial(view, camera) : null;
        RenderSystem.setShader(shader == null ? vanilla : () -> shader);
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/GameRenderer;getPositionShader()Lnet/minecraft/client/renderer/ShaderInstance;"))
    private ShaderInstance redux$clipStars(Matrix4f view, Matrix4f projection, float tick, Camera camera,
                                           boolean foggy, Runnable setupFog) {
        var shader = SkyHorizon.applies(camera) ? SkyHorizon.stars(view, camera) : null;
        return shader == null ? GameRenderer.getPositionShader() : shader;
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE", ordinal = 2, target =
        "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"))
    private void redux$keepFogBelowHorizon(VertexBuffer buffer, Matrix4f modelView, Matrix4f projection, ShaderInstance vanilla,
                                           Matrix4f view, Matrix4f skyProjection, float tick, Camera camera, boolean foggy, Runnable setupFog) {
        if (camera.getFluidInCamera() != FogType.NONE || !SkyHorizon.applies(camera) || SkyHorizon.sky() == null)
            buffer.drawWithShader(modelView, projection, vanilla);
    }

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
