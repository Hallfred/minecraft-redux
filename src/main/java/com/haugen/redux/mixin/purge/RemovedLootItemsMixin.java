package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

@Mixin(LootTable.class)
public abstract class RemovedLootItemsMixin {
    @ModifyVariable(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    private Consumer<ItemStack> redux$filterRemovedDrops(Consumer<ItemStack> output) {
        // Filters the final table output, preserving unrelated chest/mob/block drops.
        return stack -> {
            if (!ReduxContentRemovalPolicy.INSTANCE.removesItem(stack)) output.accept(stack);
        };
    }
}
