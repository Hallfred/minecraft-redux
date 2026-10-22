package com.haugen.redux.client.mixin;

import com.haugen.redux.spear.SpearItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public class SpearMovementMixin {
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 0))
    private boolean redux$chargeWithoutSlowing(boolean using) {
        return using && !(((LocalPlayer) (Object) this).getUseItem().getItem() instanceof SpearItem);
    }

    @ModifyExpressionValue(method = "canStartSprinting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean redux$sprintWhileCharging(boolean using) {
        return using && !(((LocalPlayer) (Object) this).getUseItem().getItem() instanceof SpearItem);
    }
}
