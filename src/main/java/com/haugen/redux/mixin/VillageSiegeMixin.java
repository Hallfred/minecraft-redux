package com.haugen.redux.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.VillageSiege;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VillageSiege.class)
abstract class VillageSiegeMixin {
    @Unique private long redux$lastMidnight = Long.MIN_VALUE;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getTimeOfDay(F)F"))
    private float redux$rollOnceAtMidnight(float angle, ServerLevel level) {
        if (angle != 0.5F) return angle;

        long dayTime = level.getDayTime();
        if (redux$lastMidnight == dayTime) return Math.nextUp(angle);
        redux$lastMidnight = dayTime;
        return angle;
    }
}
