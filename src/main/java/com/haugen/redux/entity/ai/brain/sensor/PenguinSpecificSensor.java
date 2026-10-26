package com.haugen.redux.entity.ai.brain.sensor;

import com.google.common.collect.ImmutableSet;
import com.haugen.redux.entity.PenguinEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.animal.Pufferfish;
import net.minecraft.world.entity.monster.Drowned;

import java.util.Objects;
import java.util.Set;

public class PenguinSpecificSensor extends Sensor<PenguinEntity> {
    private static final UniformInt AVOID_MEMORY_DURATION;

    static {
        AVOID_MEMORY_DURATION = TimeUtil.rangeOfSeconds(5, 10);
    }

    @Override
    public Set<MemoryModuleType<?>> requires() {
        return ImmutableSet.of(MemoryModuleType.AVOID_TARGET);
    }

    @Override
    protected void doTick(ServerLevel world, PenguinEntity penguin) {
        Brain<?> brain = penguin.getBrain();
        NearestVisibleLivingEntities livingTargetCache = Objects.requireNonNull(brain.getMemoryInternal(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)).orElse(NearestVisibleLivingEntities.empty());
        LivingEntity firstHostileEntity = livingTargetCache.findClosest(livingEntity -> livingEntity instanceof Pufferfish
                || livingEntity instanceof Drowned || livingEntity instanceof com.haugen.redux.entity.BarnacleEntity
                || livingEntity.getType() == com.haugen.redux.registry.ReduxEntities.OCEAN_CREEPER).orElse(null);

        if (firstHostileEntity == null) {
            return;
        }

        brain.setMemoryWithExpiry(MemoryModuleType.AVOID_TARGET, firstHostileEntity, AVOID_MEMORY_DURATION.sample(penguin.getRandom()));
    }
}

