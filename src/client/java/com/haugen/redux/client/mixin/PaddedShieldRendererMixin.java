package com.haugen.redux.client.mixin;

import com.haugen.redux.registry.ReduxItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityWithoutLevelRenderer.class)
abstract class PaddedShieldRendererMixin {
    @WrapOperation(method = "renderByItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean redux$renderPaddedShield(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || item == Items.SHIELD && stack.is(ReduxItems.PADDED_SHIELD.get());
    }
}
