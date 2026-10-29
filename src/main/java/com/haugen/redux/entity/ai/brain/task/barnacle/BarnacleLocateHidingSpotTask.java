package com.haugen.redux.entity.ai.brain.task.barnacle;

import com.haugen.redux.entity.BarnacleEntity;
import com.haugen.redux.entity.ai.brain.BarnacleBrain;
import com.haugen.redux.entity.ai.brain.task.RandomBlockSearchTask;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.jetbrains.annotations.Nullable;
import java.util.Map;

public final class BarnacleLocateHidingSpotTask extends RandomBlockSearchTask<BarnacleEntity> {
    public BarnacleLocateHidingSpotTask() {
        super(Map.of(
                ReduxMemoryModuleTypes.BARNACLE_HIDING_SPOT_POS.get(), MemoryStatus.VALUE_ABSENT,
                ReduxMemoryModuleTypes.BARNACLE_HIDING_SPOT_LOCATING_COOLDOWN.get(), MemoryStatus.VALUE_ABSENT,
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_ABSENT), 16, 8);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, BarnacleEntity mob) {
        return mob.isInWater();
    }

    @Override
    protected boolean isCandidate(ServerLevel level, BarnacleEntity mob, BlockPos pos) {
        return mob.blockPosition().closerThan(pos, 16) && BarnacleEntity.isHidingSpot(level, pos);
    }

    @Override
    protected void onResult(ServerLevel level, BarnacleEntity mob, @Nullable BlockPos pos) {
        if (pos == null) BarnacleBrain.setHidingSpotLocatingCooldown(mob);
        else mob.getBrain().setMemory(ReduxMemoryModuleTypes.BARNACLE_HIDING_SPOT_POS.get(), GlobalPos.of(level.dimension(), pos));
    }
}
