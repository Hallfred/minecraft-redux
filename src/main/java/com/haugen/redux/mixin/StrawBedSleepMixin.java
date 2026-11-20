package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.DropBlocks;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class StrawBedSleepMixin {
    @WrapWithCondition(method = "startSleepInBed", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/server/level/ServerPlayer;setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V"))
    private boolean redux$keepExistingRespawn(ServerPlayer player, ResourceKey<Level> dimension, BlockPos pos,
                                              float angle, boolean forced, boolean message) {
        return !player.level().getBlockState(pos).is(DropBlocks.STRAW_BED);
    }

    @Inject(method = "stopSleepInBed", at = @At("HEAD"))
    private void redux$rememberStrawBed(boolean immediate, boolean update, CallbackInfo ci,
                                       @Share("bed") LocalRef<BlockPos> bed) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        bed.set(player.getSleepingPos().orElse(null));
    }

    @Inject(method = "stopSleepInBed", at = @At("TAIL"))
    private void redux$consumeStrawBed(boolean immediate, boolean update, CallbackInfo ci,
                                      @Share("bed") LocalRef<BlockPos> bed) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        BlockPos pos = bed.get();
        if (pos != null && player.level().getBlockState(pos).is(DropBlocks.STRAW_BED)) {
            player.level().destroyBlock(pos, false);
        }
    }
}
