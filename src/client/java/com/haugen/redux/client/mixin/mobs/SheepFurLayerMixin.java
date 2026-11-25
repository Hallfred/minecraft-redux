package com.haugen.redux.client.mixin.mobs;

import com.haugen.redux.client.entity.variant.VariantSheepRenderer;
import com.haugen.redux.content.dye.SheepWoolDye;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.layers.SheepFurLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SheepFurLayer.class)
abstract class SheepFurLayerMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Sheep;getColor(Lnet/minecraft/world/item/DyeColor;)I",
            ordinal = 2))
    private int redux$tintDyedWool(int original, @Local(argsOnly = true) Sheep sheep) {
        var dye = SheepWoolDye.get(sheep);
        return dye == null ? original : dye.woolTint();
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/entity/layers/SheepFurLayer;SHEEP_FUR_LOCATION:Lnet/minecraft/resources/ResourceLocation;"),
            require = 2)
    private ResourceLocation redux$variantWool(ResourceLocation original, @Local(argsOnly = true) Sheep sheep) {
        return VariantSheepRenderer.woolTexture(sheep, original);
    }
}
