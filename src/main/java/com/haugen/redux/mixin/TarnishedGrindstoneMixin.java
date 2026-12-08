package com.haugen.redux.mixin;

import com.haugen.redux.item.TarnishedEquipment;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GrindstoneMenu.class)
abstract class TarnishedGrindstoneMixin {
    @ModifyReturnValue(method = "computeResult", at = @At("RETURN"))
    private ItemStack redux$keepTarnish(ItemStack result, ItemStack first, ItemStack second) {
        return TarnishedEquipment.carryTarnish(result, first, second);
    }
}
