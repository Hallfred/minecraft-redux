package com.haugen.redux.entity.ai.brain.task.penguin;

import com.haugen.redux.entity.PenguinEntity;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

import java.util.Map;
import java.util.Objects;

public final class PenguinTravelToEggSpotTask extends Behavior<PenguinEntity> {
    private static final int MAX_TRAVELLING_TICKS = 600;
    private final static float WITHING_DISTANCE = 1.5F;

    public PenguinTravelToEggSpotTask() {
        super(Map.of(
                FriendsAndFoesMemoryModuleTypes.PENGUIN_HAS_EGG.get(), MemoryStatus.VALUE_PRESENT,
                FriendsAndFoesMemoryModuleTypes.PENGUIN_EGG_POS.get(), MemoryStatus.VALUE_PRESENT
        ), MAX_TRAVELLING_TICKS);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, PenguinEntity penguin) {
        return penguin.getEggSpotPos() != null;
    }

    @Override
    protected void start(ServerLevel world, PenguinEntity penguin, long time) {
        this.walkTowardsEggSpot(penguin);
    }

    @Override
    protected boolean canStillUse(ServerLevel world, PenguinEntity penguin, long time) {
        GlobalPos eggSpotPos = penguin.getEggSpotPos();

        return eggSpotPos != null && penguin.isEggSpotAccessible(eggSpotPos.pos());
    }

    protected void tick(ServerLevel world, PenguinEntity penguin, long time) {
        if (penguin.getNavigation().isInProgress()) {
            return;
        }

        this.walkTowardsEggSpot(penguin);
    }

    @Override
    protected void stop(ServerLevel world, PenguinEntity penguin, long time) {
        penguin.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        GlobalPos eggSpotPos = penguin.getEggSpotPos();

        if (
                eggSpotPos != null &&
                        (
                                !eggSpotPos.pos().closerToCenterThan(penguin.position(), WITHING_DISTANCE)
                                        || !penguin.isEggSpotAccessible(eggSpotPos.pos())
                        )
        ) {
            penguin.setHasEgg(false);
            penguin.setInLoveTime(600);
            penguin.getBrain().eraseMemory(FriendsAndFoesMemoryModuleTypes.PENGUIN_EGG_POS.get());
        }
    }

    private void walkTowardsEggSpot(PenguinEntity penguin) {
        GlobalPos eggSpotPos = Objects.requireNonNull(penguin.getBrain().getMemoryInternal(FriendsAndFoesMemoryModuleTypes.PENGUIN_EGG_POS.get())).orElse(null);

        if (eggSpotPos == null) {
            return;
        }

        BehaviorUtils.setWalkAndLookTargetMemories(
                penguin,
                eggSpotPos.pos().immutable(),
                0.6F,
                0
        );
    }
}
