package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.CalanchiTerrain;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseChunk.class)
abstract class CalanchiNoiseChunkMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/levelgen/NoiseRouter;finalDensity()Lnet/minecraft/world/level/levelgen/DensityFunction;"))
    private DensityFunction redux$calanchiDensity(DensityFunction density) {
        return CalanchiTerrain.shape(density, false);
    }

    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/levelgen/NoiseRouter;initialDensityWithoutJaggedness()Lnet/minecraft/world/level/levelgen/DensityFunction;"))
    private DensityFunction redux$calanchiPreliminaryDensity(DensityFunction density) {
        return CalanchiTerrain.shape(density, true);
    }
}
