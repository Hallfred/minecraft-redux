package com.haugen.redux.mixin;

import com.haugen.redux.content.biome.BiomeEnvironment;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightningBolt.class)
abstract class DuneLightningMixin {
    @Shadow private int life;
    @Inject(method = "tick", at = @At("HEAD"))
    private void redux$fulgurite(CallbackInfo ci) {
        LightningBolt bolt = (LightningBolt)(Object)this;
        if (life == 2 && bolt.level() instanceof ServerLevel level) BiomeEnvironment.lightningStrike(level, bolt.blockPosition());
    }
}
