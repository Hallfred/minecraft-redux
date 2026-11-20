package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereConfig;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class UnderwaterMobLightingMixin {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void redux$underwaterAmbientLight(Entity entity, float partialTick, CallbackInfoReturnable<Integer> result) {
        var config = AtmosphereConfig.INSTANCE;
        if (!config.enabled || !config.lighting || !(entity instanceof Mob) || !entity.isUnderWater()) return;
        int light = result.getReturnValueI();
        int sky = Math.max(LightTexture.sky(light), entity.level().isDay() ? 6 : 5);
        result.setReturnValue(LightTexture.pack(Math.max(LightTexture.block(light), 2), sky));
    }
}
