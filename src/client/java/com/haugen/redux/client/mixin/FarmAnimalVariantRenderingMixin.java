package com.haugen.redux.client.mixin;

import com.haugen.redux.content.drop.FarmAnimalVariant;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class FarmAnimalVariantRenderingMixin {
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void redux$colorClimateVariant(EntityModel<?> model, PoseStack pose, VertexConsumer vertices, int light,
                                           int overlay, int color, Operation<Void> original,
                                           @Local(argsOnly = true) LivingEntity entity) {
        int tint = switch (FarmAnimalVariant.of(entity)) {
            case TEMPERATE -> -1;
            case WARM -> 0xFFC78D61;
            case COLD -> 0xFFBAC9DA;
        };
        original.call(model, pose, vertices, light, overlay, FastColor.ARGB32.multiply(color, tint));
    }
}
