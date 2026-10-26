package com.haugen.redux.entity.ai.goal.mauler;

import com.haugen.redux.entity.MaulerEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;

public final class MaulerWanderAroundFarGoal extends WaterAvoidingRandomStrollGoal {
    public MaulerWanderAroundFarGoal(PathfinderMob pathAwareEntity, double d) {
        super(pathAwareEntity, d);
    }

    @Override
    public boolean canUse() {
        if (((MaulerEntity) this.mob).isBurrowedDown()) {
            return false;
        }

        return super.canUse();
    }
}
