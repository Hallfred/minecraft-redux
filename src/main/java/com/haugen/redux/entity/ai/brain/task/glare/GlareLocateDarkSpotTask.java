package com.haugen.redux.entity.ai.brain.task.glare;

import com.haugen.redux.entity.GlareEntity;
import com.haugen.redux.entity.ai.brain.GlareBrain;
import com.haugen.redux.entity.ai.brain.task.RandomBlockSearchTask;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TimeUtil;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.LightLayer;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class GlareLocateDarkSpotTask extends RandomBlockSearchTask<GlareEntity> {
    public GlareLocateDarkSpotTask() {
        super(Map.of(
                ReduxMemoryModuleTypes.GLARE_DARK_SPOT_LOCATING_COOLDOWN.get(), MemoryStatus.VALUE_ABSENT,
                ReduxMemoryModuleTypes.GLARE_DARK_SPOT_POS.get(), MemoryStatus.VALUE_ABSENT
        ), 16);
    }

    public static boolean canLocateDarkSpot(GlareEntity glare) {
        var level = glare.level();

        var isDay = level.isDay();

        var canSeeSky = level.canSeeSky(glare.blockPosition());

        return !glare.isLeashed()
                && !glare.isOrderedToSit()
                && !glare.isPassenger()
                && !glare.isBaby()
                && glare.isTame()
                && (!isDay || !canSeeSky);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, GlareEntity glare) {
        return GlareLocateDarkSpotTask.canLocateDarkSpot(glare);
    }

    @Override
    protected boolean isCandidate(ServerLevel level, GlareEntity mob, BlockPos pos) {
        return level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                && level.getBrightness(LightLayer.BLOCK, pos) == 0
                && level.getBlockState(pos.below()).entityCanStandOn(level, pos, mob);
    }

    @Override
    protected void onResult(ServerLevel level, GlareEntity mob, @Nullable BlockPos pos) {
        if (pos == null) GlareBrain.setDarkSpotLocatingCooldown(mob, TimeUtil.rangeOfSeconds(10, 10));
        else mob.getBrain().setMemory(ReduxMemoryModuleTypes.GLARE_DARK_SPOT_POS.get(), GlobalPos.of(level.dimension(), pos));
    }
}
