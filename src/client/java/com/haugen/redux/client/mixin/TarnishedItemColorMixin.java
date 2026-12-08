package com.haugen.redux.client.mixin;

import com.haugen.redux.item.TarnishedEquipment;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemColors.class)
abstract class TarnishedItemColorMixin {
    @ModifyReturnValue(method = "getColor", at = @At("RETURN"))
    private int redux$tintTarnishedEquipment(int color, ItemStack stack, int layer) {
        return layer == 0 && TarnishedEquipment.isTarnished(stack)
                ? FastColor.ARGB32.multiply(color, 0xFFC2AB88) : color;
    }
}
