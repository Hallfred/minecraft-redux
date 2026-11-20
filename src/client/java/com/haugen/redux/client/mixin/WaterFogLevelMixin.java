package com.haugen.redux.client.mixin;

import com.haugen.redux.client.atmosphere.AtmosphereRendering;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class WaterFogLevelMixin {
    @Inject(method = "setBlocksDirty", at = @At("HEAD"))
    private void redux$invalidateWaterColumn(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
        AtmosphereRendering.invalidateWaterColumn((ClientLevel) (Object) this, pos.getX(), pos.getZ());
    }

    @Inject(method = "onChunkLoaded", at = @At("HEAD"))
    private void redux$invalidateWaterChunk(ChunkPos pos, CallbackInfo ci) {
        AtmosphereRendering.invalidateWaterChunk((ClientLevel) (Object) this, pos.x, pos.z);
    }
}
