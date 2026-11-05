package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureMapLoot;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.function.Consumer;

@Mixin(LootTable.class)
public abstract class StructureMapLootMixin {
    @Shadow public abstract LootContextParamSet getParamSet();

    @WrapMethod(method = "fill")
    private void redux$scopeContainerLoot(Container container, LootParams parameters, long seed, Operation<Void> original) {
        // A data pack can assign a generic table to a container instead of declaring type=chest.
        try (var ignored = StructureMapLoot.begin(LootContextParamSets.CHEST)) {
            original.call(container, parameters, seed);
        }
    }

    @WrapMethod(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V")
    private void redux$excludeStructureMaps(LootContext context, Consumer<ItemStack> output, Operation<Void> original) {
        try (var ignored = StructureMapLoot.begin(getParamSet())) {
            if (!StructureMapLoot.active()) {
                original.call(context, output);
                return;
            }
            // Also catch prefilled map entries and maps supplied by nested/data-pack loot tables.
            Consumer<ItemStack> filtered = stack -> {
                if (!stack.isEmpty() && !stack.is(Items.FILLED_MAP)) output.accept(stack);
            };
            original.call(context, filtered);
        }
    }
}
