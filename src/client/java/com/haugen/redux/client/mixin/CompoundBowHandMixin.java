package com.haugen.redux.client.mixin;

import com.haugen.redux.item.CompoundBowItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ItemInHandRenderer.class)
public abstract class CompoundBowHandMixin {
    @ModifyConstant(method = "renderArmWithItem", constant = @Constant(floatValue = 20.0F))
    private float redux$slowerBowDraw(float vanilla, @Local(argsOnly = true) ItemStack stack) {
        return stack.getItem() instanceof CompoundBowItem ? CompoundBowItem.DRAW_TICKS : vanilla;
    }

    @WrapOperation(method = {"evaluateWhichHandsToRender", "selectionUsingItemWhileHoldingBowLike"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean redux$compoundBowHands(ItemStack stack, Item item, Operation<Boolean> original) {
        return (item == Items.BOW && stack.getItem() instanceof CompoundBowItem) || original.call(stack, item);
    }
}
