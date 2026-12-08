package com.haugen.redux.mixin;

import com.haugen.redux.item.TarnishedEquipment;
import com.haugen.redux.registry.ReduxDataComponents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RepairItemRecipe.class)
abstract class TarnishedCraftingRepairMixin {
    @ModifyReturnValue(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"))
    private ItemStack redux$keepTarnish(ItemStack result, CraftingInput input, HolderLookup.Provider registries) {
        if (result.isDamageableItem() && input.items().stream().anyMatch(TarnishedEquipment::isTarnished)) {
            result.set(ReduxDataComponents.TARNISHED, true);
        }
        return result;
    }
}
