package com.haugen.redux.client.mixin;

import com.haugen.redux.client.content.DyeRendering;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BlockEntityWithoutLevelRenderer.class)
abstract class DyedBlockItemRendererMixin {
    @ModifyArg(method = "renderByItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;renderItem(Lnet/minecraft/world/level/block/entity/BlockEntity;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)Z"), index = 0)
    private BlockEntity redux$dyedItem(BlockEntity original, @Local(argsOnly = true) ItemStack stack) {
        var model = DyeRendering.itemModel(Block.byItem(stack.getItem()));
        return model == null ? original : model;
    }
}
