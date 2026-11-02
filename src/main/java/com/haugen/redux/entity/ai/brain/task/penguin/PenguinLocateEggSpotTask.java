package com.haugen.redux.entity.ai.brain.task.penguin;

import com.haugen.redux.entity.PenguinEntity;
import com.haugen.redux.entity.ai.brain.task.RandomBlockSearchTask;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class PenguinLocateEggSpotTask extends RandomBlockSearchTask<PenguinEntity> {
    public PenguinLocateEggSpotTask() {
        super(Map.of(
                ReduxMemoryModuleTypes.PENGUIN_HAS_EGG.get(), MemoryStatus.VALUE_PRESENT,
                ReduxMemoryModuleTypes.PENGUIN_EGG_POS.get(), MemoryStatus.VALUE_ABSENT
        ), 16);
    }

    @Override
    protected boolean isCandidate(ServerLevel level, PenguinEntity mob, BlockPos pos) {
        return mob.isEggSpotAccessible(pos);
    }

    @Override
    protected void onResult(ServerLevel level, PenguinEntity mob, @Nullable BlockPos pos) {
        if (pos == null) {
            mob.setHasEgg(false);
            mob.setInLoveTime(600);
        } else mob.getBrain().setMemory(ReduxMemoryModuleTypes.PENGUIN_EGG_POS.get(), GlobalPos.of(level.dimension(), pos));
    }

    @Override
    protected void onCancelled(ServerLevel level, PenguinEntity mob) {
        // An interrupted search can retry without losing the egg.
    }
}
