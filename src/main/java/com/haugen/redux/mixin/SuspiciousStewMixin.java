package com.haugen.redux.mixin;

import com.haugen.redux.content.food.FoodContent;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.SuspiciousStewItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SuspiciousStewItem.class)
public abstract class SuspiciousStewMixin {
    @WrapOperation(
            method = "finishUsingItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z")
    )
    private boolean redux$keepOnlyHealing(LivingEntity entity, MobEffectInstance effect, Operation<Boolean> original) {
        return FoodContent.applyHealingEffect(entity, effect);
    }
}