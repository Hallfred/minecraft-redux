package com.haugen.redux.mixin.mobs;

import com.haugen.redux.content.mobs.MobInteractions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobInteractionsMixin {
    @Shadow @Final protected GoalSelector goalSelector;
    @Shadow @Final protected GoalSelector targetSelector;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void redux$addInteractions(CallbackInfo ci) {
        MobInteractions.addGoals((Mob) (Object) this, goalSelector, targetSelector);
    }
}
