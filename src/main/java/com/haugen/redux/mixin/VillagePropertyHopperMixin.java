package com.haugen.redux.mixin;

import com.haugen.redux.content.village.VillageProperty;
import com.haugen.redux.registry.ReduxDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(HopperBlockEntity.class)
abstract class VillagePropertyHopperMixin {
    @ModifyArg(method = "tryTakeInItemFromSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/Container;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/item/ItemStack;"),
            index = 2)
    private static ItemStack redux$clearPropertyOnAutomation(ItemStack stack) {
        if (!stack.has(ReduxDataComponents.VILLAGE_PROPERTY)) return stack;
        // The hopper restores the original marked stack if the transfer fails.
        var extracted = stack.copy();
        VillageProperty.clearMark(extracted);
        return extracted;
    }
}
