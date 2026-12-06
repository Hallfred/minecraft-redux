package com.haugen.redux.mixin;

import com.haugen.redux.registry.ReduxItems;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ElytraItem.class)
abstract class ElytraRepairMixin {
    @ModifyExpressionValue(method = "isValidRepairItem", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/item/Items;PHANTOM_MEMBRANE:Lnet/minecraft/world/item/Item;"))
    private Item redux$useClothForRepair(Item original) {
        return ReduxItems.CLOTH.get();
    }
}
