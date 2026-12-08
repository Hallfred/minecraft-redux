package com.haugen.redux.client.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Gui.class)
abstract class ExperienceHudMixin {
    @Inject(method = "isExperienceBarVisible", at = @At("HEAD"), cancellable = true)
    private void redux$hideExperience(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(false);
    }
}
