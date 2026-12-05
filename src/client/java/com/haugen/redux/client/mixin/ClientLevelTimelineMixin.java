package com.haugen.redux.client.mixin;

import com.haugen.redux.timeline.DayClock;
import com.haugen.redux.timeline.TimelineTracks;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
abstract class ClientLevelTimelineMixin {
    @WrapWithCondition(method = "tickTime", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;setDayTime(J)V"))
    private boolean redux$advanceDay(ClientLevel level, long dayTime) {
        return DayClock.advances(level.getGameTime());
    }

    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
    private void redux$starBrightness(float partialTick, CallbackInfoReturnable<Float> cir) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        float track = (float) TimelineTracks.number(level, "minecraft:visual/star_brightness", 0);
        cir.setReturnValue(Math.max(cir.getReturnValue(), track));
    }
}