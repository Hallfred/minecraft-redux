package com.haugen.redux.entity.ai.brain.task.crab;

import com.haugen.redux.entity.CrabEntity;
import com.haugen.redux.entity.ai.brain.task.RandomBlockSearchTask;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class CrabLocateBurrowSpotTask extends RandomBlockSearchTask<CrabEntity> {
    public CrabLocateBurrowSpotTask() {
        super(Map.of(
                ReduxMemoryModuleTypes.CRAB_HAS_EGG.get(), MemoryStatus.VALUE_PRESENT,
                ReduxMemoryModuleTypes.CRAB_BURROW_POS.get(), MemoryStatus.VALUE_ABSENT
        ), 16);
    }

    @Override
    protected boolean checkExtraStartConditions(
            ServerLevel world,
            CrabEntity crab
    ) {
        return crab.isCloseToHomePos(6.0F);
    }

    @Override
    protected boolean isCandidate(ServerLevel level, CrabEntity mob, BlockPos pos) {
        return mob.isBurrowSpotAccessible(pos);
    }

    @Override
    protected void onResult(ServerLevel level, CrabEntity mob, @Nullable BlockPos pos) {
        if (pos == null) {
            mob.setHasEgg(false);
            mob.setInLoveTime(600);
        } else mob.getBrain().setMemory(ReduxMemoryModuleTypes.CRAB_BURROW_POS.get(), GlobalPos.of(level.dimension(), pos));
    }

    @Override
    protected void onCancelled(ServerLevel level, CrabEntity mob) {
        // An interrupted search can retry without losing the egg.
    }
}
