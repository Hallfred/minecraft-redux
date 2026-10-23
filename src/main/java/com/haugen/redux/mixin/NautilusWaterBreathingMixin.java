package com.haugen.redux.mixin;

import com.haugen.redux.content.ocean.NautilusContent;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectUtil.class)
public class NautilusWaterBreathingMixin {
    @Inject(method = "hasWaterBreathing", at = @At("HEAD"), cancellable = true)
    private static void redux$nautilusBreathing(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity.hasEffect(NautilusContent.BREATH_OF_THE_NAUTILUS)) cir.setReturnValue(true);
    }
}
