package com.haugen.redux.mixin;

import com.haugen.redux.registry.ReduxItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class SilverSwordDamageMixin {
    @WrapOperation(
            method = "attack",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z")
    )
    private boolean redux$bonusDamageToUndead(Entity target, DamageSource source, float amount, Operation<Boolean> original) {
        Player player = (Player) (Object) this;
        if (player.getMainHandItem().is(ReduxItems.SILVER_SWORD.get()) && target.getType().is(EntityTypeTags.UNDEAD))
            amount += 2.0F;
        return original.call(target, source, amount);
    }
}