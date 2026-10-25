package com.haugen.redux.entity.ai.brain.task.glare;

import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.GlareEntity;
import com.haugen.redux.entity.ai.brain.GlareBrain;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TimeUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

import java.util.Map;

public final class GlareTravelToGlowBerriesTask extends Behavior<GlareEntity> {
    private static final int MAX_TRAVELLING_TICKS = 300;
    private final static float WITHING_DISTANCE = 1.5F;

    public GlareTravelToGlowBerriesTask() {
        super(Map.of(
                FriendsAndFoesMemoryModuleTypes.GLARE_GLOW_BERRIES_POS.get(), MemoryStatus.VALUE_PRESENT
        ), MAX_TRAVELLING_TICKS);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, GlareEntity glare) {
        GlobalPos glowBerriesPos = glare.getGlowBerriesPos();

        if (!FriendsAndFoes.getConfig().enableGlareGriefing || glare.isLeashed() || glare.isOrderedToSit() || !glare.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty())
            return false;
        assert glowBerriesPos != null;
        return glare.canEatGlowBerriesAt(glowBerriesPos.pos()) && !glowBerriesPos.pos().closerToCenterThan(glare.position(), WITHING_DISTANCE);
    }

    @Override
    protected void start(ServerLevel world, GlareEntity glare, long time) {
        this.flyTowardsGlowBerries(glare);
    }

    @Override
    protected boolean canStillUse(ServerLevel world, GlareEntity glare, long time) {
        GlobalPos glowBerriesPos = glare.getGlowBerriesPos();

        return glowBerriesPos != null
                && glare.canEatGlowBerriesAt(glowBerriesPos.pos())
                && (!glowBerriesPos.pos().closerToCenterThan(glare.position(), WITHING_DISTANCE)
                || glare.getNavigation().isInProgress())
                && FriendsAndFoes.getConfig().enableGlareGriefing
                && !glare.isLeashed()
                && !glare.isOrderedToSit()
                && glare.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty();
    }

    protected void tick(ServerLevel world, GlareEntity glare, long time) {
        if (glare.getNavigation().isInProgress()) {
            return;
        }

        this.flyTowardsGlowBerries(glare);
    }

    @Override
    protected void stop(ServerLevel world, GlareEntity glare, long time) {
        glare.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        GlobalPos glowBerriesPos = glare.getGlowBerriesPos();

        if (
                glowBerriesPos != null &&
                        (
                                !glowBerriesPos.pos().closerToCenterThan(glare.position(), WITHING_DISTANCE)
                                        || !glare.canEatGlowBerriesAt(glowBerriesPos.pos())
                        )
        ) {
            glare.getBrain().eraseMemory(FriendsAndFoesMemoryModuleTypes.GLARE_GLOW_BERRIES_POS.get());
            GlareBrain.setLocatingGlowBerriesCooldown(glare, TimeUtil.rangeOfSeconds(10, 20));
        }
    }

    private void flyTowardsGlowBerries(GlareEntity glare) {
        GlobalPos glowBerriesPos = glare.getGlowBerriesPos();

        if (glowBerriesPos == null) {
            return;
        }

        BehaviorUtils.setWalkAndLookTargetMemories(
                glare,
                new BlockPos(glowBerriesPos.pos()),
                1.0F,
                0
        );
    }
}
