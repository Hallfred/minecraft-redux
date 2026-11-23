package com.haugen.redux.client.mixin.mobs;

import com.haugen.redux.entity.ShulkerShells;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.layers.ShulkerHeadLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShulkerHeadLayer.class)
abstract class ShulkerHeadLayerMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/ShulkerRenderer;getTextureLocation(Lnet/minecraft/world/item/DyeColor;)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation redux$headTexture(ResourceLocation original, @Local(argsOnly = true) Shulker shulker) {
        ResourceLocation texture = ShulkerShells.texture(shulker);
        return texture == null ? original : texture;
    }
}
