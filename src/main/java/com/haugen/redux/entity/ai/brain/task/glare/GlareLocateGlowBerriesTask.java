package com.haugen.redux.entity.ai.brain.task.glare;

import com.haugen.redux.entity.GlareEntity;
import com.haugen.redux.entity.ai.brain.GlareBrain;
import com.haugen.redux.entity.ai.brain.task.RandomBlockSearchTask;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TimeUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.block.CaveVines;
import org.jetbrains.annotations.Nullable;
import java.util.Map;

public final class GlareLocateGlowBerriesTask extends RandomBlockSearchTask<GlareEntity> {
    public GlareLocateGlowBerriesTask() {
        super(Map.of(
                ReduxMemoryModuleTypes.GLARE_LOCATING_GLOW_BERRIES_COOLDOWN.get(), MemoryStatus.VALUE_ABSENT,
                ReduxMemoryModuleTypes.GLARE_GLOW_BERRIES_POS.get(), MemoryStatus.VALUE_ABSENT), 16, 8);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, GlareEntity mob) {
        return !mob.isLeashed() && !mob.isOrderedToSit() && !mob.isPassenger()
                && mob.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty();
    }

    @Override
    protected boolean isCandidate(ServerLevel level, GlareEntity mob, BlockPos pos) {
        return CaveVines.hasGlowBerries(level.getBlockState(pos));
    }

    @Override
    protected void onResult(ServerLevel level, GlareEntity mob, @Nullable BlockPos pos) {
        if (pos == null) GlareBrain.setLocatingGlowBerriesCooldown(mob, TimeUtil.rangeOfSeconds(10, 10));
        else mob.getBrain().setMemory(ReduxMemoryModuleTypes.GLARE_GLOW_BERRIES_POS.get(), GlobalPos.of(level.dimension(), pos));
    }
}
