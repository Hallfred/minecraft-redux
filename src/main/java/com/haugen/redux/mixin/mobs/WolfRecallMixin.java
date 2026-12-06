package com.haugen.redux.mixin.mobs;

import com.haugen.redux.entity.WolfRecall;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TamableAnimal.class)
abstract class WolfRecallMixin implements WolfRecall {
    @Unique private static final int RECALL_TICKS = 200;
    @Unique private long redux$recallUntil;

    @Override
    public void redux$recallTo(Player owner) {
        TamableAnimal wolf = (TamableAnimal) (Object) this;
        wolf.setOrderedToSit(false);
        wolf.setInSittingPose(false);
        wolf.setTarget(null);
        redux$recallUntil = wolf.level().getGameTime() + RECALL_TICKS;
        wolf.getNavigation().moveTo(owner, 1.25);
    }

    @ModifyReturnValue(method = "shouldTryTeleportToOwner", at = @At("RETURN"))
    private boolean redux$followOnFootDuringRecall(boolean shouldTeleport) {
        TamableAnimal animal = (TamableAnimal) (Object) this;
        return shouldTeleport && animal.level().getGameTime() >= redux$recallUntil;
    }
}
