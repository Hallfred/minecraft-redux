package com.haugen.redux.entity.ai.brain;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.haugen.redux.compat.version.VersionedEntityType;
import com.haugen.redux.entity.PenguinEntity;
import com.haugen.redux.entity.ai.brain.task.penguin.*;
import com.haugen.redux.registry.FriendsAndFoesActivities;
import com.haugen.redux.registry.FriendsAndFoesEntityTypes;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import com.haugen.redux.registry.FriendsAndFoesSensorTypes;
import com.haugen.redux.registry.tag.FriendsAndFoesTags;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Predicate;


@SuppressWarnings({"deprecation", "unchecked"})
public final class PenguinBrain {
    public static final List<MemoryModuleType<?>> MEMORY_MODULES;
    public static final List<SensorType<? extends Sensor<? super PenguinEntity>>> SENSORS;
    public static final Brain.Provider<PenguinEntity> BRAIN_PROVIDER;
    private static final UniformInt WING_FLAP_COOLDOWN;

    static {
        SENSORS = List.of(
                SensorType.NEAREST_LIVING_ENTITIES,
                SensorType.NEAREST_PLAYERS,
                SensorType.NEAREST_ADULT,
                FriendsAndFoesSensorTypes.PENGUIN_SPECIFIC_SENSOR.get(),
                FriendsAndFoesSensorTypes.PENGUIN_TEMPTATIONS.get()
        );
        MEMORY_MODULES = List.of(
                MemoryModuleType.TEMPTING_PLAYER,
                MemoryModuleType.TEMPTATION_COOLDOWN_TICKS,

                MemoryModuleType.IS_TEMPTED,

                MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                MemoryModuleType.PATH,
                MemoryModuleType.LOOK_TARGET,
                MemoryModuleType.WALK_TARGET,
                MemoryModuleType.BREED_TARGET,
                MemoryModuleType.IS_PANICKING,
                MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                MemoryModuleType.NEAREST_VISIBLE_PLAYER,
                MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM,
                MemoryModuleType.AVOID_TARGET,
                FriendsAndFoesMemoryModuleTypes.PENGUIN_HAS_EGG.get(),
                FriendsAndFoesMemoryModuleTypes.PENGUIN_EGG_POS.get(),
                FriendsAndFoesMemoryModuleTypes.PENGUIN_WING_FLAP_COOLDOWN.get()
        );
        BRAIN_PROVIDER = Brain.provider(
                MEMORY_MODULES,
                SENSORS

        );
        WING_FLAP_COOLDOWN = TimeUtil.rangeOfSeconds(15, 60);
    }

    public static Brain<PenguinEntity> create(Dynamic<?> dynamic) {
        Brain<PenguinEntity> brain = BRAIN_PROVIDER.makeBrain(dynamic);

        addActivities(brain);

        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.useDefaultActivity();

        return brain;
    }

    private static void addActivities(Brain<PenguinEntity> brain) {

        addCoreActivities(brain);
        addIdleActivities(brain);
        addLayEggActivities(brain);
        addAvoidActivities(brain);

    }

    private static void addCoreActivities(Brain<PenguinEntity> brain) {

        brain.addActivity(

                Activity.CORE,
                0,
                ImmutableList.of(
                        new AnimalPanic<>(1.4F),
                        new LookAtTargetSink(45, 90),
                        new MoveToTargetSink(),
                        new PenguinSwimToAirTask(),
                        new CountDownCooldownTicks(MemoryModuleType.TEMPTATION_COOLDOWN_TICKS),
                        new CountDownCooldownTicks(FriendsAndFoesMemoryModuleTypes.PENGUIN_WING_FLAP_COOLDOWN.get())
                )
        );
    }

    private static void addAvoidActivities(Brain<PenguinEntity> brain) {

        brain.addActivityAndRemoveMemoryWhenStopped(

                Activity.AVOID,
                10,
                ImmutableList.of(
                        SetWalkTargetAwayFrom.entity(MemoryModuleType.AVOID_TARGET, 1.4F, 16, true)
                ),
                MemoryModuleType.AVOID_TARGET
        );
    }

    private static void addLayEggActivities(Brain<PenguinEntity> brain) {

        brain.addActivityWithConditions(

                FriendsAndFoesActivities.PENGUIN_LAY_EGG.get(),
                ImmutableList.of(
                        Pair.of(0, new PenguinLocateEggSpotTask()),
                        Pair.of(1, new PenguinTravelToEggSpotTask()),
                        Pair.of(2, new PenguinLayEggTask())
                ),
                ImmutableSet.of(
                        Pair.of(FriendsAndFoesMemoryModuleTypes.PENGUIN_HAS_EGG.get(), MemoryStatus.VALUE_PRESENT)
                )
        );
    }

    private static void addIdleActivities(Brain<PenguinEntity> brain) {

        brain.addActivityWithConditions(

                Activity.IDLE,
                ImmutableList.of(
                        Pair.of(0, SetEntityLookTargetSometimes.create(VersionedEntityType.PLAYER, 6.0F, UniformInt.of(30, 60))),
                        Pair.of(1, new FollowTemptation(penguin -> 1.25f)),
                        Pair.of(2, new PenguinBreedTask(FriendsAndFoesEntityTypes.PENGUIN.get())),
                        Pair.of(3, BabyFollowAdult.create(UniformInt.of(5, 16), 1.25f)),
                        Pair.of(4, new RunOne<>(
                                ImmutableList.of(
                                        Pair.of(new PenguinWingFlapTask(), 3),
                                        Pair.of(new PenguinSwimWithPlayerTask(), 5),
                                        Pair.of(RandomStroll.stroll(1.0f), 1),
                                        Pair.of(SetWalkTargetFromLookTarget.create(1.0f, 3), 1),
                                        Pair.of(new DoNothing(30, 60), 1)
                                )
                        ))
                ),
                ImmutableSet.of(
                        Pair.of(FriendsAndFoesMemoryModuleTypes.PENGUIN_HAS_EGG.get(), MemoryStatus.VALUE_ABSENT),
                        Pair.of(FriendsAndFoesMemoryModuleTypes.PENGUIN_EGG_POS.get(), MemoryStatus.VALUE_ABSENT)
                ));
    }

    public static void updateActivities(PenguinEntity penguin) {
        penguin.getBrain().setActiveActivityToFirstValid(
                ImmutableList.of(
                        Activity.AVOID,
                        Activity.FIGHT,
                        FriendsAndFoesActivities.PENGUIN_LAY_EGG.get(),
                        Activity.IDLE
                )
        );
    }

    public static void updateMemories(PenguinEntity penguin) {
        if (penguin.hasEgg()) {
            penguin.getBrain().setMemory(FriendsAndFoesMemoryModuleTypes.PENGUIN_HAS_EGG.get(), true);
        } else {
            penguin.getBrain().eraseMemory(FriendsAndFoesMemoryModuleTypes.PENGUIN_HAS_EGG.get());
        }
    }

    public static void setWingFlapCooldown(PenguinEntity penguin) {
        penguin.getBrain().setMemory(FriendsAndFoesMemoryModuleTypes.PENGUIN_WING_FLAP_COOLDOWN.get(), WING_FLAP_COOLDOWN.sample(penguin.getRandom()));
    }

    public static Predicate<ItemStack> getTemptations() {
        return itemStack -> itemStack.is(FriendsAndFoesTags.PENGUIN_TEMPT_ITEMS);
    }
}
