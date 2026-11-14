package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.continent.ContinentalClimate;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Coordinate queries, including locate and structure checks, share the final-terrain depth model. */
@Mixin(MultiNoiseBiomeSource.class)
abstract class ContinentalBiomeDepthMixin {
    @Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("HEAD"), cancellable = true)
    private void redux$terrainRelativeDepth(int x, int y, int z, Climate.Sampler sampler, CallbackInfoReturnable<Holder<Biome>> ci) {
        var seed = ContinentalClimate.seed(sampler);
        if (seed != null) ci.setReturnValue(seed.surface((MultiNoiseBiomeSource) (Object) this).biome(x, y, z, sampler));
    }
}
