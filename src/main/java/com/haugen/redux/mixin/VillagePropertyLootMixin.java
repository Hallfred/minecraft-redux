package com.haugen.redux.mixin;

import com.haugen.redux.content.village.VillageProperty;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LootTable.class)
abstract class VillagePropertyLootMixin {
    @ModifyArg(method = "fill", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V"), index = 1)
    private ItemStack redux$markVillageProperty(ItemStack stack, @Local(argsOnly = true) Container container) {
        return VillageProperty.markGeneratedStack(stack, container);
    }
}
