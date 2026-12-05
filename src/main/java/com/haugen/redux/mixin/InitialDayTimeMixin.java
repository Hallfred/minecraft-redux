package com.haugen.redux.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class InitialDayTimeMixin {
    @Inject(method = "setInitialSpawn", at = @At("RETURN"))
    private static void redux$startInMorning(ServerLevel level, ServerLevelData data, boolean bonusChest,
                                             boolean debug, CallbackInfo ci) {
        if (!debug) level.setDayTime(1000L);
    }
}
