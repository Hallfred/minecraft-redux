package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereRendering;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientChunkCache.class)
abstract class WaterFogChunkCacheMixin {
    @Shadow @Final private ClientLevel level;

    @Inject(method = "replaceBiomes", at = @At("RETURN"))
    private void redux$invalidateWaterBiomes(int x, int z, FriendlyByteBuf data, CallbackInfo ci) {
        AtmosphereRendering.invalidateWaterChunk(level, x, z);
    }

}
