package com.haugen.redux.client.mixin;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PigRenderer.class)
abstract class PigRendererMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Pig;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"), cancellable = true)
    private void redux$climateTexture(Pig pig, CallbackInfoReturnable<ResourceLocation> cir) {
        switch (FarmAnimalVariant.of(pig)) {
            case WARM -> cir.setReturnValue(MinecraftRedux.id("textures/entity/pig/warm_pig.png"));
            case COLD -> cir.setReturnValue(MinecraftRedux.id("textures/entity/pig/cold_pig.png"));
            case TEMPERATE -> { }
        }
    }
}
