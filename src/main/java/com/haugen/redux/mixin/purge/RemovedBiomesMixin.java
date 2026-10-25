package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiNoiseBiomeSource.class)
public abstract class RemovedBiomesMixin {
    @Unique
    private volatile Climate.ParameterList<Holder<Biome>> redux$allowedBiomes;

    @Shadow
    private Climate.ParameterList<Holder<Biome>> parameters() {
        throw new AssertionError();
    }

    @Inject(method = "getNoiseBiome(Lnet/minecraft/world/level/biome/Climate$TargetPoint;)Lnet/minecraft/core/Holder;",
            at = @At("HEAD"), cancellable = true)
    private void redux$sampleAllowedBiome(Climate.TargetPoint point, CallbackInfoReturnable<Holder<Biome>> callback) {
        // Resolve lazily, after vanilla has resolved its registry holders. During
        // world-preset decoding those holders may not be bound yet. Keep the
        // original possible-biome catalogue for decoration ordering at old/new
        // chunk borders; only new climate sampling is replaced.
        var allowed = redux$allowedBiomes;
        if (allowed == null) {
            synchronized (this) {
                allowed = redux$allowedBiomes;
                if (allowed == null) {
                    allowed = ReduxWorldgenRemovalPolicy.INSTANCE.replaceBiomes(parameters());
                    redux$allowedBiomes = allowed;
                }
            }
        }
        callback.setReturnValue(allowed.findValue(point));
    }
}
