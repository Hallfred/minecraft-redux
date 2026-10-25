package com.haugen.redux.client.mixin;

import com.haugen.redux.client.content.spear.SpearRendering;
import com.haugen.redux.item.SpearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemRenderer.class)
public class SpearItemModelMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private BakedModel redux$heldSpear(BakedModel original, ItemStack stack, ItemDisplayContext context,
                                       boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model) {
        if (stack.getItem() instanceof SpearItem && (context.firstPerson()
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
            return SpearRendering.heldModel(stack);
        }
        return original;
    }
}
