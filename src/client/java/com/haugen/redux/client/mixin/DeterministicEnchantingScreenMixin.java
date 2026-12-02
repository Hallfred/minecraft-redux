package com.haugen.redux.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentScreen.class)
public abstract class DeterministicEnchantingScreenMixin {
    @ModifyExpressionValue(method = "renderBg", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/player/LocalPlayer;experienceLevel:I"))
    private int redux$ignoreExperienceLevel(int experienceLevel) {
        return Integer.MAX_VALUE;
    }

    @ModifyExpressionValue(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/EnchantmentMenu;getGoldCount()I"))
    private int redux$requireOneLapis(int lapisCount) {
        return lapisCount > 0 ? 3 : 0;
    }
}