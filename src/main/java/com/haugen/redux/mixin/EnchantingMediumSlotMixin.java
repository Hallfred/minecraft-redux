package com.haugen.redux.mixin;

import com.haugen.redux.content.enchantment.EnchantingCatalysts;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.inventory.EnchantmentMenu$3")
abstract class EnchantingMediumSlotMixin {
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void redux$acceptEnchantingMedia(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(EnchantingCatalysts.isMedium(stack));
    }
}
