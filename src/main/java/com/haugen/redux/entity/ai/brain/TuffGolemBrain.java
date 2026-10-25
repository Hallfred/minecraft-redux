package com.haugen.redux.entity.ai.brain;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.haugen.redux.compat.version.VersionedEntityType;
import com.haugen.redux.entity.TuffGolemEntity;
import com.haugen.redux.entity.ai.brain.task.tuffgolem.TuffGolemGoToHomePositionTask;
import com.haugen.redux.entity.ai.brain.task.tuffgolem.TuffGolemLookAroundTask;
import com.haugen.redux.entity.ai.brain.task.tuffgolem.TuffGolemSleepTask;
import com.haugen.redux.entity.ai.brain.task.tuffgolem.TuffGolemWanderAroundTask;
import com.haugen.redux.registry.FriendsAndFoesActivities;
import com.haugen.redux.registry.FriendsAndFoesEntityTypes;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.*;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;

import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public final class TuffGolemBrain {
    public static final List<MemoryModuleType<?>> MEMORY_MODULES;
    public static final List<SensorType<? extends Sensor<? super TuffGolemEntity>>> SENSORS;
    public static final Brain.Provider<TuffGolemEntity> BRAIN_PROVIDER;
    private static final UniformInt SLEEP_COOLDOWN_PROVIDER;

    static {
        SENSORS = List.of(
                SensorType.NEAREST_LIVING_ENTITIES,
                SensorType.NEAREST_PLAYERS
        );
        MEMORY_MODULES = List.of(
                MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                MemoryModuleType.PATH,
                MemoryModuleType.LOOK_TARGET,
                MemoryModuleType.WALK_TARGET,
                MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                FriendsAndFoesMemoryModuleTypes.TUFF_GOLEM_SLEEP_COOLDOWN.get()
        );
        BRAIN_PROVIDER = Brain.provider(
                MEMORY_MODULES,
                SENSORS

        );
        SLEEP_COOLDOWN_PROVIDER = UniformInt.of(6000, 8000);
    }

    public static Brain<TuffGolemEntity> create(Dynamic<?> dynamic) {
        Brain<TuffGolemEntity> brain = BRAIN_PROVIDER.makeBrain(dynamic);

        addActivities(brain);

        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.useDefaultActivity();

        return brain;
    }

    private static void addActivities(Brain<TuffGolemEntity> brain) {

        addCoreActivities(brain);
        addHomeActivities(brain);
        addIdleActivities(brain);

    }

    private static void addCoreActivities(Brain<TuffGolemEntity> brain) {

        brain.addActivity(

                Activity.CORE,
                0,
                ImmutableList.of(
                        new TuffGolemLookAroundTask(45, 90),
                        new TuffGolemWanderAroundTask(),
                        new CountDownCooldownTicks(FriendsAndFoesMemoryModuleTypes.TUFF_GOLEM_SLEEP_COOLDOWN.get())
                ));
    }

    private static void addHomeActivities(Brain<TuffGolemEntity> brain) {

        brain.addActivityWithConditions(

                FriendsAndFoesActivities.TUFF_GOLEM_HOME.get(),
                ImmutableList.of(
                        Pair.of(0, new TuffGolemGoToHomePositionTask()),
                        Pair.of(1, new TuffGolemSleepTask())
                ),
                ImmutableSet.of(
                        Pair.of(MemoryModuleType.LOOK_TARGET, MemoryStatus.VALUE_ABSENT),
                        Pair.of(MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT),
                        Pair.of(FriendsAndFoesMemoryModuleTypes.TUFF_GOLEM_SLEEP_COOLDOWN.get(), MemoryStatus.VALUE_ABSENT)
                )
        );
    }

    private static void addIdleActivities(Brain<TuffGolemEntity> brain) {

        brain.addActivityWithConditions(

                Activity.IDLE,
                ImmutableList.of(
                        Pair.of(0,
                                new RunOne(
                                        ImmutableList.of(
                                                Pair.of(SetEntityLookTargetSometimes.create(VersionedEntityType.PLAYER, 6.0F, UniformInt.of(30, 60)), 3),

                                                Pair.of(SetEntityLookTargetSometimes.create(FriendsAndFoesEntityTypes.COPPER_GOLEM.get(), 6.0F, UniformInt.of(30, 60)), 2),

                                                Pair.of(SetEntityLookTargetSometimes.create(FriendsAndFoesEntityTypes.TUFF_GOLEM.get(), 6.0F, UniformInt.of(30, 60)), 2),
                                                Pair.of(SetEntityLookTargetSometimes.create(VersionedEntityType.IRON_GOLEM, 6.0F, UniformInt.of(30, 60)), 1)
                                        )
                                )
                        ),
                        Pair.of(1,
                                new RunOne(
                                        ImmutableMap.of(
                                                MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT
                                        ),
                                        ImmutableList.of(
                                                Pair.of(new DoNothing(60, 80), 2),
                                                Pair.of(BehaviorBuilder.triggerIf(TuffGolemBrain::isNotImmobilized, RandomStroll.stroll(0.6F)), 1),
                                                Pair.of(BehaviorBuilder.triggerIf(TuffGolemBrain::isNotImmobilized, SetWalkTargetFromLookTarget.create(0.6F, 2)), 1)
                                        )
                                )
                        )
                ),
                ImmutableSet.of(
                        Pair.of(FriendsAndFoesMemoryModuleTypes.TUFF_GOLEM_SLEEP_COOLDOWN.get(), MemoryStatus.VALUE_PRESENT)
                )
        );
    }

    public static void updateActivities(TuffGolemEntity tuffGolem) {
        tuffGolem.getBrain().setActiveActivityToFirstValid(
                ImmutableList.of(
                        FriendsAndFoesActivities.TUFF_GOLEM_HOME.get(),
                        Activity.IDLE
                )
        );
    }

    public static void resetSleepCooldown(TuffGolemEntity tuffGolem) {
        tuffGolem.getBrain().eraseMemory(FriendsAndFoesMemoryModuleTypes.TUFF_GOLEM_SLEEP_COOLDOWN.get());
    }

    public static void setSleepCooldown(TuffGolemEntity tuffGolem) {
        tuffGolem.getBrain().setMemory(FriendsAndFoesMemoryModuleTypes.TUFF_GOLEM_SLEEP_COOLDOWN.get(), SLEEP_COOLDOWN_PROVIDER.sample(tuffGolem.getRandom()));
    }

    private static boolean isNotImmobilized(TuffGolemEntity tuffGolem) {
        return tuffGolem.isNotImmobilized();
    }
}
