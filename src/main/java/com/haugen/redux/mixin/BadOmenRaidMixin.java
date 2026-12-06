package com.haugen.redux.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.effect.BadOmenMobEffect")
abstract class BadOmenRaidMixin {
    @ModifyExpressionValue(method = "applyEffectTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;isVillage(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean redux$disableOmenAtVillages(boolean isVillage) {
        return false;
    }
}
