package com.haugen.redux.mixin;

import com.haugen.redux.advancement.ReduxAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class AdvancementPlayerTravelMixin {
    @Unique private Entity redux$cart;
    @Unique private Vec3 redux$railStart;

    @Inject(method = "tick", at = @At("TAIL"))
    private void redux$travel(CallbackInfo ci) {
        var player = (ServerPlayer) (Object) this;
        var vehicle = player.getVehicle();
        if (vehicle instanceof AbstractMinecart && player.isAlive()) {
            if (redux$cart != vehicle) {
                redux$cart = vehicle;
                redux$railStart = vehicle.position();
            } else if (vehicle.position().distanceToSqr(redux$railStart) >= 1_000_000) {
                ReduxAdvancements.award(player, "on_a_rail");
            }
        } else {
            redux$cart = null;
            redux$railStart = null;
        }
        if (vehicle instanceof Pig && vehicle.fallDistance >= 5) ReduxAdvancements.award(player, "when_pigs_fly");
    }
}
