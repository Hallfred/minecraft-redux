package com.haugen.redux.entity.ai.brain.task;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;

/** A bounded search with uniform reservoir sampling and no per-candidate allocations. */
public abstract class RandomBlockSearchTask<E extends Mob> extends Behavior<E> {
    private static final int POSITIONS_PER_TICK = 256;
    private final int horizontalRange;
    private final int verticalRange;
    private Iterator<BlockPos> positions;
    private BlockPos origin;
    private BlockPos selected;
    private int matches;

    protected RandomBlockSearchTask(Map<MemoryModuleType<?>, MemoryStatus> memories, int horizontalRange, int verticalRange) {
        super(memories, 100);
        this.horizontalRange = horizontalRange;
        this.verticalRange = verticalRange;
    }

    @Override
    protected void start(ServerLevel level, E mob, long time) {
        origin = mob.blockPosition().immutable();
        positions = BlockPos.withinManhattan(origin, horizontalRange, verticalRange, horizontalRange).iterator();
        selected = null;
        matches = 0;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, E mob, long time) {
        return positions != null && hasRequiredMemories(mob) && checkExtraStartConditions(level, mob);
    }

    @Override
    protected void tick(ServerLevel level, E mob, long time) {
        if (!origin.closerThan(mob.blockPosition(), 4)) {
            finish(level, mob, null);
            return;
        }
        for (int examined = 0; examined < POSITIONS_PER_TICK && positions.hasNext(); examined++) {
            BlockPos pos = positions.next();
            if (level.hasChunkAt(pos) && isCandidate(level, mob, pos)
                    && mob.getRandom().nextInt(++matches) == 0) selected = pos.immutable();
        }
        if (!positions.hasNext()) {
            finish(level, mob, selected != null && level.hasChunkAt(selected) && isCandidate(level, mob, selected)
                    ? selected : null);
        }
    }

    private void finish(ServerLevel level, E mob, @Nullable BlockPos result) {
        positions = null;
        selected = null;
        onResult(level, mob, result);
    }

    @Override
    protected void stop(ServerLevel level, E mob, long time) {
        if (positions != null) finish(level, mob, null);
    }

    protected abstract boolean isCandidate(ServerLevel level, E mob, BlockPos pos);

    protected abstract void onResult(ServerLevel level, E mob, @Nullable BlockPos pos);
}
