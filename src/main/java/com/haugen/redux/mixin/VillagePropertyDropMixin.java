package com.haugen.redux.mixin;

import com.haugen.redux.content.village.VillageProperty;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
abstract class VillagePropertyDropMixin {
    @Inject(method = "setItem", at = @At("HEAD"))
    private void redux$clearVillageProperty(ItemStack stack, CallbackInfo ci) {
        VillageProperty.clearMark(stack);
    }
}
