package com.haugen.redux.mixin;

import com.haugen.redux.registry.ReduxItems;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class ShieldDamageMixin {
    @Unique
    private boolean redux$paddedShieldBlocked;

    @ModifyExpressionValue(
            method = "hurt",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isDamageSourceBlocked(Lnet/minecraft/world/damagesource/DamageSource;)Z")
    )
    private boolean redux$captureBlockingShield(boolean blocked) {
        redux$paddedShieldBlocked = blocked
                && ((LivingEntity) (Object) this).getUseItem().is(ReduxItems.PADDED_SHIELD.get());
        return blocked;
    }

    @ModifyVariable(
            method = "hurt",
            at = @At(value = "FIELD", target = "Lnet/minecraft/tags/DamageTypeTags;IS_FREEZING:Lnet/minecraft/tags/TagKey;"),
            index = 2
    )
    private float redux$partialShieldBlock(float damage, @Local(index = 4) boolean blockedByShield,
                                           @Local(index = 5) float blockedDamage) {
        if (blockedByShield && blockedDamage > 0.0F && !redux$paddedShieldBlocked)
            return blockedDamage * 0.5F;
        return damage;
    }
}