package com.haugen.redux.entity.ai.brain.task.crab;

import com.haugen.redux.entity.CrabEntity;
import com.haugen.redux.entity.animation.CrabAnimations;
import com.haugen.redux.entity.pose.FriendsAndFoesEntityPose;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import com.haugen.redux.util.MovementUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

import java.util.Map;

public final class CrabDanceTask extends Behavior<CrabEntity> {
    private final static int DANCE_DURATION = CrabAnimations.DANCE.get().lengthInTicks() * 60;

    public CrabDanceTask() {
        super(
                Map.of(
                        FriendsAndFoesMemoryModuleTypes.CRAB_IS_DANCING.get(), MemoryStatus.VALUE_PRESENT,
                        MemoryModuleType.BREED_TARGET, MemoryStatus.VALUE_ABSENT,
                        MemoryModuleType.TEMPTING_PLAYER, MemoryStatus.VALUE_ABSENT,
                        FriendsAndFoesMemoryModuleTypes.CRAB_HAS_EGG.get(), MemoryStatus.VALUE_ABSENT,
                        FriendsAndFoesMemoryModuleTypes.CRAB_BURROW_POS.get(), MemoryStatus.VALUE_ABSENT
                ), DANCE_DURATION
        );
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, CrabEntity crab) {
        return !crab.onClimbable()
                && crab.isDancing();
    }

    @Override
    protected void start(ServerLevel world, CrabEntity crab, long time) {
        MovementUtil.stopMovement(crab);
        crab.startDanceAnimation();
    }

    @Override
    protected boolean canStillUse(ServerLevel world, CrabEntity crab, long time) {
        return !crab.onClimbable()
                && crab.isDancing();
    }

    @Override
    protected void stop(ServerLevel world, CrabEntity crab, long time) {
        crab.setEntityPose(FriendsAndFoesEntityPose.IDLE);
    }
}
