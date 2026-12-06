package com.haugen.redux.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class SurvivalDebugInfoMixin {
    @ModifyReturnValue(method = "isReducedDebugInfo", at = @At("RETURN"))
    private boolean redux$reduceSurvivalDebugInfo(boolean reduced) {
        return reduced || ((Object) this instanceof LocalPlayer player
                && !player.isCreative() && !player.isSpectator() && !player.hasPermissions(2));
    }
}
