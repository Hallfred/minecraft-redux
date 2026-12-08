package com.haugen.redux.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceOrb.class)
abstract class ExperienceOrbRemovalMixin {
    @Inject(method = "award", at = @At("HEAD"), cancellable = true)
    private static void redux$skipOrbAward(ServerLevel level, Vec3 pos, int value, CallbackInfo ci) {
        ci.cancel();
    }
}
