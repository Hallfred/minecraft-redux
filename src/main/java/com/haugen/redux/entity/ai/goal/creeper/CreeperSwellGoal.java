package com.haugen.redux.entity.ai.goal.creeper;

import com.haugen.redux.entity.base.BaseCreeper;
import net.minecraft.world.entity.ai.goal.SwellGoal;

public class CreeperSwellGoal extends SwellGoal {

    private final BaseCreeper baseCreeper;

    public CreeperSwellGoal(BaseCreeper creeper) {
        super(creeper);
        this.baseCreeper = creeper;
    }

    @Override
    public boolean canUse() {
        return baseCreeper.canSwell() && (baseCreeper.isIgnited() || super.canUse());
    }
}
