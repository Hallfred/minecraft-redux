package com.haugen.redux.mixin.mobs;

import com.haugen.redux.entity.ai.goal.ShadowSuspiciousPlayerGoal;
import net.minecraft.world.entity.animal.IronGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IronGolem.class)
abstract class IronGolemReputationMixin {
    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void redux$shadowSuspiciousPlayers(CallbackInfo ci) {
        IronGolem golem = (IronGolem) (Object) this;
        ((MobAccessor) golem).redux$getGoals().addGoal(3, new ShadowSuspiciousPlayerGoal(golem));
    }
}
