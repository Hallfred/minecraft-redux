package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

@Mixin(LootTable.class)
public abstract class RemovedLootItemsMixin {
    @ModifyVariable(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    private Consumer<ItemStack> redux$filterRemovedDrops(Consumer<ItemStack> output) {
        boolean chestLoot = ((LootTable) (Object) this).getParamSet() == LootContextParamSets.CHEST;
        return stack -> {
            if (!ReduxContentRemovalPolicy.INSTANCE.removesItem(stack) && !(chestLoot && stack.is(Items.DIAMOND))) {
                if (EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream()
                        .anyMatch(holder -> holder.is(Enchantments.MENDING))) {
                    var remaining = EnchantmentHelper.updateEnchantments(stack,
                            mutable -> mutable.removeIf(holder -> holder.is(Enchantments.MENDING)));
                    if (remaining.isEmpty() && stack.is(Items.ENCHANTED_BOOK)) {
                        stack.remove(DataComponents.STORED_ENCHANTMENTS);
                        stack = stack.transmuteCopy(Items.BOOK);
                    }
                }
                output.accept(stack);
            }
        };
    }
}
