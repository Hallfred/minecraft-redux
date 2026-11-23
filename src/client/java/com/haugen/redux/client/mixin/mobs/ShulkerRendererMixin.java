package com.haugen.redux.client.mixin.mobs;

import com.haugen.redux.entity.ShulkerShells;
import net.minecraft.client.renderer.entity.ShulkerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShulkerRenderer.class)
abstract class ShulkerRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/monster/Shulker;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void redux$shellTexture(Shulker shulker, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation texture = ShulkerShells.texture(shulker);
        if (texture != null) cir.setReturnValue(texture);
    }
}
