package com.haugen.redux.entity.ai.brain.task.coppergolem;

import com.haugen.redux.entity.CopperGolemEntity;
import com.haugen.redux.entity.ai.brain.CopperGolemBrain;
import com.haugen.redux.entity.ai.brain.task.RandomBlockSearchTask;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import com.haugen.redux.registry.ReduxTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TimeUtil;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.jetbrains.annotations.Nullable;
import java.util.Map;

public final class CopperGolemLocateButtonTask extends RandomBlockSearchTask<CopperGolemEntity> {
    public CopperGolemLocateButtonTask() {
        super(Map.of(
                ReduxMemoryModuleTypes.COPPER_GOLEM_PRESS_BUTTON_COOLDOWN.get(), MemoryStatus.VALUE_ABSENT,
                ReduxMemoryModuleTypes.COPPER_GOLEM_BUTTON_POS.get(), MemoryStatus.VALUE_ABSENT,
                ReduxMemoryModuleTypes.COPPER_GOLEM_IS_OXIDIZED.get(), MemoryStatus.VALUE_ABSENT), 16, 8);
    }

    @Override
    protected boolean isCandidate(ServerLevel level, CopperGolemEntity mob, BlockPos pos) {
        return level.getBlockState(pos).is(ReduxTags.BlockTags.COPPER_BUTTONS);
    }

    @Override
    protected void onResult(ServerLevel level, CopperGolemEntity mob, @Nullable BlockPos pos) {
        if (pos == null) CopperGolemBrain.setPressButtonCooldown(mob, TimeUtil.rangeOfSeconds(10, 10));
        else mob.getBrain().setMemory(ReduxMemoryModuleTypes.COPPER_GOLEM_BUTTON_POS.get(), GlobalPos.of(level.dimension(), pos));
    }
}
