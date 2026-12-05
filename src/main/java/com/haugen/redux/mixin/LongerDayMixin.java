package com.haugen.redux.mixin;

import com.haugen.redux.timeline.DayClock;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
abstract class LongerDayMixin {
    @WrapWithCondition(method = "tickTime", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
    private boolean redux$advanceDay(ServerLevel level, long dayTime) {
        return DayClock.advances(level.getGameTime());
    }
}
