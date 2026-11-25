package com.haugen.redux.mixin;

import com.haugen.redux.content.dye.DyeContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShulkerBoxColoring;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShulkerBoxColoring.class)
abstract class ExtraShulkerBoxColoringMixin {
    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
            at = @At("HEAD"), cancellable = true)
    private void redux$matchesExtraDye(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (input.ingredientCount() != 2 || redux$findDye(input) == null) return;
        cir.setReturnValue(input.items().stream().anyMatch(stack -> Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock));
    }

    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true)
    private void redux$recolorExtraBox(CraftingInput input, HolderLookup.Provider registries,
                                      CallbackInfoReturnable<ItemStack> cir) {
        var dye = redux$findDye(input);
        if (dye == null) return;
        for (ItemStack stack : input.items()) {
            if (Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock) {
                cir.setReturnValue(stack.transmuteCopy(dye.box(), 1));
                return;
            }
        }
    }

    @Unique
    private static DyeContent.ColorSet redux$findDye(CraftingInput input) {
        for (ItemStack stack : input.items()) {
            var dye = DyeContent.byDye(stack.getItem());
            if (dye != null) return dye;
        }
        return null;
    }
}
