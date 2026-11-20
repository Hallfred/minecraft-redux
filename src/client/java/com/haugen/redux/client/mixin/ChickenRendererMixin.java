package com.haugen.redux.client.mixin;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Chicken;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChickenRenderer.class)
abstract class ChickenRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Chicken;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void redux$climateTexture(Chicken chicken, CallbackInfoReturnable<ResourceLocation> cir) {
        switch (FarmAnimalVariant.of(chicken)) {
            case WARM -> cir.setReturnValue(MinecraftRedux.id("textures/entity/chicken/warm_chicken.png"));
            case COLD -> cir.setReturnValue(MinecraftRedux.id("textures/entity/chicken/cold_chicken.png"));
            case TEMPERATE -> { }
        }
    }
}
