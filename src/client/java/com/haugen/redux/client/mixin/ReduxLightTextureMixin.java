package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereConfig;
import com.haugen.redux.client.atmosphere.BetaLightCurve;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
public abstract class ReduxLightTextureMixin {
    @Shadow @Final private NativeImage lightPixels;
    @Shadow @Final private Minecraft minecraft;

    // Run only when vanilla updates its lightmap, immediately before its existing upload.
    @Inject(method = "updateLightTexture", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void redux$applyBetaLight(float partialTick, CallbackInfo ci) {
        AtmosphereConfig config = AtmosphereConfig.INSTANCE;
        if (!config.enabled || !config.lighting || minecraft.level == null
                || !minecraft.level.dimension().equals(Level.OVERWORLD)) return;
        // Let vanilla own special vision, lightning and boss darkening, including effect fades.
        boolean specialLighting = minecraft.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE
            || minecraft.level.getSkyFlashTime() > 0
            || minecraft.gameRenderer.getDarkenWorldAmount(partialTick) > 0.0F;
        if (minecraft.getCameraEntity() instanceof LivingEntity living
            && (living.hasEffect(MobEffects.NIGHT_VISION) || living.hasEffect(MobEffects.DARKNESS)
                || living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.CONDUIT_POWER))) specialLighting = true;
        if (specialLighting) return;
        float skyDarken = BetaLightCurve.skyDarken(minecraft.level.getSkyDarken(partialTick));
        float gamma = minecraft.options.gamma().get().floatValue() * config.gammaInfluence;
        float strength = config.coloredLighting ? config.coloredLightStrength : 0;
        boolean reference = config.referenceMode || !config.stylizedLighting;
        for (int sky = 0; sky < 16; sky++) {
            for (int block = 0; block < 16; block++) {
                // Text and emissive draws sample the full-bright texel.
                int color = block == 15 && sky == 15 ? 0xFFFFFFFF
                        : BetaLightCurve.lightmapColor(block, sky, skyDarken, config.minimumBrightness,
                                gamma, strength, reference);
                lightPixels.setPixelRGBA(block, sky, color);
            }
        }
    }
}
