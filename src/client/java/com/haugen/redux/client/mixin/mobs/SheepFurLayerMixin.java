package com.haugen.redux.client.mixin.mobs;

import com.haugen.redux.client.entity.variant.VariantSheepRenderer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.layers.SheepFurLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SheepFurLayer.class)
abstract class SheepFurLayerMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/entity/layers/SheepFurLayer;SHEEP_FUR_LOCATION:Lnet/minecraft/resources/ResourceLocation;"),
            require = 2)
    private ResourceLocation redux$variantWool(ResourceLocation original, @Local(argsOnly = true) Sheep sheep) {
        return VariantSheepRenderer.woolTexture(sheep, original);
    }
}
