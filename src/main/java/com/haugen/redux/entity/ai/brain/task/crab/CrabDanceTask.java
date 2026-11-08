package com.haugen.redux.entity.ai.brain.task.crab;

import com.haugen.redux.entity.CrabEntity;
import com.haugen.redux.entity.animation.CrabAnimations;
import com.haugen.redux.entity.pose.ReduxEntityPose;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import com.haugen.redux.util.MovementUtil;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

public final class CrabDanceTask extends Behavior<CrabEntity> {

    private long ends;

    public CrabDanceTask() {
        super(
                Map.of(
                        ReduxMemoryModuleTypes.CRAB_IS_DANCING.get(), MemoryStatus.VALUE_PRESENT,
                        MemoryModuleType.BREED_TARGET, MemoryStatus.VALUE_ABSENT,
                        MemoryModuleType.TEMPTING_PLAYER, MemoryStatus.VALUE_ABSENT,
                        ReduxMemoryModuleTypes.CRAB_HAS_EGG.get(), MemoryStatus.VALUE_ABSENT,
                        ReduxMemoryModuleTypes.CRAB_BURROW_POS.get(), MemoryStatus.VALUE_ABSENT
                ), Integer.MAX_VALUE
        );
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, CrabEntity crab) {
        return !crab.onClimbable()
                && crab.isDancing();
    }

    @Override
    protected void start(ServerLevel world, CrabEntity crab, long time) {
        ends = time + CrabAnimations.DANCE.get(crab.animationCatalog()).lengthInTicks() * 60;
        MovementUtil.stopMovement(crab);
        crab.startDanceAnimation();
    }

    @Override
    protected boolean canStillUse(ServerLevel world, CrabEntity crab, long time) {
        return time < ends && !crab.onClimbable()
                && crab.isDancing();
    }

    @Override
    protected void stop(ServerLevel world, CrabEntity crab, long time) {
        crab.setEntityPose(ReduxEntityPose.IDLE);
    }
}
