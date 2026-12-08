package com.haugen.redux.mixin;

import com.haugen.redux.registry.ReduxStatusEffects;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.MilkBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MilkBucketItem.class)
abstract class SiphoningMilkMixin {
    @WrapOperation(method = "finishUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean redux$keepSiphoning(LivingEntity entity, Operation<Boolean> original) {
        var siphoning = ReduxStatusEffects.SIPHONING.holder();
        if (!entity.hasEffect(siphoning)) return original.call(entity);

        boolean removed = false;
        for (var effect : List.copyOf(entity.getActiveEffects())) {
            if (!effect.is(siphoning)) removed |= entity.removeEffect(effect.getEffect());
        }
        return removed;
    }
}
