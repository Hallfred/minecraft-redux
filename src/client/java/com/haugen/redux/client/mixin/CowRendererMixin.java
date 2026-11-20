package com.haugen.redux.client.mixin;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CowRenderer.class)
abstract class CowRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Cow;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void redux$climateTexture(Cow cow, CallbackInfoReturnable<ResourceLocation> cir) {
        switch (FarmAnimalVariant.of(cow)) {
            case WARM -> cir.setReturnValue(MinecraftRedux.id("textures/entity/cow/warm_cow.png"));
            case COLD -> cir.setReturnValue(MinecraftRedux.id("textures/entity/cow/cold_cow.png"));
            case TEMPERATE -> { }
        }
    }
}
