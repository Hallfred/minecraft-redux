package com.haugen.redux.client.mixin;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.WarmGoat;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GoatRenderer.class)
abstract class GoatRendererMixin {
	@Unique
	private static final ResourceLocation REDUX_WARM_TEXTURE = MinecraftRedux.id("textures/entity/goat/mountain_goat.png");

	@Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/goat/Goat;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
	private void redux$warmCoat(Goat goat, CallbackInfoReturnable<ResourceLocation> cir) {
		if (((WarmGoat)goat).redux$isWarmGoat()) cir.setReturnValue(REDUX_WARM_TEXTURE);
	}
}
