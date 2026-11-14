package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.continent.ContinentalDensity;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RandomState.class)
abstract class ContinentalRandomStateMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void redux$initializeClimate(NoiseGeneratorSettings settings, HolderGetter<NormalNoise.NoiseParameters> noises,
                                        long seed, CallbackInfo ci) {
        ContinentalDensity.initializeClimate((RandomState) (Object) this, settings);
    }
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;noiseRouter()Lnet/minecraft/world/level/levelgen/NoiseRouter;"))
    private NoiseRouter redux$bindContinents(NoiseGeneratorSettings receiver, NoiseGeneratorSettings settings,
                                            HolderGetter<NormalNoise.NoiseParameters> noises, long seed) {
        return ContinentalDensity.bind(receiver.noiseRouter(), seed);
    }
}
