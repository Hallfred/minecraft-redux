package com.haugen.redux.mixin;

import com.haugen.redux.entity.ai.ZombieAvoidCampfireGoal;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Zombie.class)
public abstract class ZombieMixin {
    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void redux$addCampfireAvoidance(CallbackInfo ci) {
        Zombie zombie = (Zombie) (Object) this;
        // Priority 1 overrides ordinary pursuit (generally priority 2).
        ((MobGoalSelectorAccessor) zombie).redux$getGoalSelector()
                .addGoal(1, new ZombieAvoidCampfireGoal(zombie));
    }
}
