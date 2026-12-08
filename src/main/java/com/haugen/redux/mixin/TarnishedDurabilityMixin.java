package com.haugen.redux.mixin;

import com.haugen.redux.item.TarnishedEquipment;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
abstract class TarnishedDurabilityMixin {
    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    private int redux$increaseTarnishedWear(int amount) {
        ItemStack stack = (ItemStack) (Object) this;
        if (amount <= 0 || !TarnishedEquipment.isTarnished(stack)) return amount;
        return (int) Math.min(2L * amount, Integer.MAX_VALUE - stack.getDamageValue());
    }
}
