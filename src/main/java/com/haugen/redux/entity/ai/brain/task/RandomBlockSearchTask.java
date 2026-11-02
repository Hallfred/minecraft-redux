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
    private final int radius;
    private Iterator<BlockPos> positions;
    private BlockPos origin;
    private BlockPos selected;
    private int matches;

    protected RandomBlockSearchTask(Map<MemoryModuleType<?>, MemoryStatus> memories, int horizontalRange, int verticalRange) {
        this(memories, horizontalRange, verticalRange, 0);
    }

    /** Search the same strict-radius sphere as the original egg and dark-spot searches. */
    protected RandomBlockSearchTask(Map<MemoryModuleType<?>, MemoryStatus> memories, int radius) {
        this(memories, radius - 1, radius - 1, radius);
    }

    private RandomBlockSearchTask(Map<MemoryModuleType<?>, MemoryStatus> memories, int horizontalRange, int verticalRange, int radius) {
        super(memories, Math.max(100, Math.toIntExact(((2L * horizontalRange + 1) * (2L * horizontalRange + 1)
                * (2L * verticalRange + 1) + POSITIONS_PER_TICK - 1) / POSITIONS_PER_TICK) + 4));
        this.horizontalRange = horizontalRange;
        this.verticalRange = verticalRange;
        this.radius = radius;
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
            cancel(level, mob);
            return;
        }
        for (int examined = 0; examined < POSITIONS_PER_TICK && positions.hasNext(); examined++) {
            BlockPos pos = positions.next();
            if ((radius == 0 || origin.closerThan(pos, radius)) && level.hasChunkAt(pos) && isCandidate(level, mob, pos)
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
        if (positions != null) cancel(level, mob);
    }

    private void cancel(ServerLevel level, E mob) {
        positions = null;
        selected = null;
        onCancelled(level, mob);
    }

    /** Cancellation is distinct from completing a search with no matches. */
    protected void onCancelled(ServerLevel level, E mob) {
        onResult(level, mob, null);
    }

    protected abstract boolean isCandidate(ServerLevel level, E mob, BlockPos pos);

    protected abstract void onResult(ServerLevel level, E mob, @Nullable BlockPos pos);
}
