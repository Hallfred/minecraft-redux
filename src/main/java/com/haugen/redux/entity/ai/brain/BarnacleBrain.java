package com.haugen.redux.entity.ai.brain;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.haugen.redux.compat.version.VersionedEntity;
import com.haugen.redux.entity.BarnacleEntity;
import com.haugen.redux.entity.ai.brain.task.SetSwimTargetAwayFrom;
import com.haugen.redux.entity.ai.brain.task.barnacle.BarnacleHideTask;
import com.haugen.redux.entity.ai.brain.task.barnacle.BarnacleLocateHidingSpotTask;
import com.haugen.redux.entity.ai.brain.task.barnacle.BarnacleTentacleAttackTask;
import com.haugen.redux.entity.ai.brain.task.barnacle.BarnacleTravelToHidingSpotTask;
import com.haugen.redux.registry.FriendsAndFoesActivities;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import com.haugen.redux.registry.FriendsAndFoesSensorTypes;
import com.haugen.redux.registry.tag.FriendsAndFoesTags;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;

import java.util.List;
import java.util.Optional;


public final class BarnacleBrain {
    public static final List<MemoryModuleType<?>> MEMORY_MODULES;
    public static final List<SensorType<? extends Sensor<? super BarnacleEntity>>> SENSORS;
    public static final Brain.Provider<BarnacleEntity> BRAIN_PROVIDER;
    private static final UniformInt TENTACLE_ATTACK_COOLDOWN;
    private static final UniformInt TENTACLE_ATTACK_RETRY_COOLDOWN;
    private static final UniformInt HIDING_SPOT_LOCATING_COOLDOWN;

    static {
        SENSORS = List.of(
                SensorType.NEAREST_LIVING_ENTITIES,
                SensorType.NEAREST_PLAYERS,
                SensorType.HURT_BY,
                FriendsAndFoesSensorTypes.BARNACLE_ATTACKABLES_SENSOR.get(),
                FriendsAndFoesSensorTypes.BARNACLE_SPECIFIC_SENSOR.get()
        );
        MEMORY_MODULES = List.of(
                MemoryModuleType.NEAREST_LIVING_ENTITIES,
                MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                MemoryModuleType.NEAREST_PLAYERS,
                MemoryModuleType.NEAREST_VISIBLE_PLAYER,
                MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER,
                MemoryModuleType.NEAREST_ATTACKABLE,
                MemoryModuleType.HURT_BY,
                MemoryModuleType.HURT_BY_ENTITY,
                MemoryModuleType.ANGRY_AT,
                MemoryModuleType.PATH,
                MemoryModuleType.LOOK_TARGET,
                MemoryModuleType.WALK_TARGET,
                MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                MemoryModuleType.AVOID_TARGET,
                MemoryModuleType.ATTACK_TARGET,
                MemoryModuleType.ATTACK_COOLING_DOWN,
                MemoryModuleType.HAS_HUNTING_COOLDOWN,
                FriendsAndFoesMemoryModuleTypes.BARNACLE_TENTACLE_ATTACK_COOLDOWN.get(),
                FriendsAndFoesMemoryModuleTypes.BARNACLE_HIDING_SPOT_POS.get(),
                FriendsAndFoesMemoryModuleTypes.BARNACLE_HIDING_SPOT_LOCATING_COOLDOWN.get()
        );
        BRAIN_PROVIDER = Brain.provider(
                MEMORY_MODULES,
                SENSORS

        );
        TENTACLE_ATTACK_COOLDOWN = TimeUtil.rangeOfSeconds(20, 40);
        TENTACLE_ATTACK_RETRY_COOLDOWN = TimeUtil.rangeOfSeconds(3, 6);
        HIDING_SPOT_LOCATING_COOLDOWN = TimeUtil.rangeOfSeconds(10, 60);
    }


    public BarnacleBrain() {
    }

    public static Brain<BarnacleEntity> create(Dynamic<?> dynamic) {
        Brain<BarnacleEntity> brain = BRAIN_PROVIDER.makeBrain(dynamic);

        addActivities(brain);

        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.useDefaultActivity();

        return brain;
    }

    private static void addActivities(Brain<BarnacleEntity> brain) {

        addCoreActivities(brain);
        addFightActivities(brain);
        addAvoidActivities(brain);
        addHideActivities(brain);
        addIdleActivities(brain);

    }

    private static void addCoreActivities(Brain<BarnacleEntity> brain) {

        brain.addActivity(

                Activity.CORE,
                0,
                ImmutableList.of(
                        new LookAtTargetSink(45, 90),
                        new MoveToTargetSink(),
                        new CountDownCooldownTicks(FriendsAndFoesMemoryModuleTypes.BARNACLE_TENTACLE_ATTACK_COOLDOWN.get()),
                        new CountDownCooldownTicks(FriendsAndFoesMemoryModuleTypes.BARNACLE_HIDING_SPOT_LOCATING_COOLDOWN.get())
                )
        );
    }

    private static void addIdleActivities(Brain<BarnacleEntity> brain) {

        brain.addActivity(

                Activity.IDLE,
                ImmutableList.of(
                        Pair.of(0, makeStartAttackingTask()),
                        Pair.of(1, new BarnacleLocateHidingSpotTask()),
                        Pair.of(2, makeRandomWanderTask())
                )
        );
    }

    private static void addHideActivities(Brain<BarnacleEntity> brain) {

        brain.addActivityWithConditions(

                FriendsAndFoesActivities.BARNACLE_HIDE.get(),
                ImmutableList.of(
                        Pair.of(0, makeStartAttackingTask()),
                        Pair.of(1, new BarnacleTravelToHidingSpotTask()),
                        Pair.of(2, new BarnacleHideTask())
                ),
                ImmutableSet.of(
                        Pair.of(FriendsAndFoesMemoryModuleTypes.BARNACLE_HIDING_SPOT_POS.get(), MemoryStatus.VALUE_PRESENT)
                )
        );
    }

    private static void addFightActivities(Brain<BarnacleEntity> brain) {

        brain.addActivityAndRemoveMemoriesWhenStopped(

                Activity.FIGHT,
                ImmutableList.of(
                        Pair.of(0, makeStopAttackingTask()),
                        Pair.of(1, new BarnacleTentacleAttackTask()),
                        Pair.of(2, SetWalkTargetFromAttackTargetIfTargetOutOfReach.create(1.0F)),
                        Pair.of(3, MeleeAttack.create(20))
                ),
                ImmutableSet.of(
                        Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT)
                ),
                ImmutableSet.of(
                        MemoryModuleType.ATTACK_TARGET
                )
        );
    }

    private static void addAvoidActivities(Brain<BarnacleEntity> brain) {

        brain.addActivityAndRemoveMemoryWhenStopped(

                Activity.AVOID,
                10,
                ImmutableList.of(
                        SetSwimTargetAwayFrom.entity(MemoryModuleType.AVOID_TARGET, 1.4F, 16, true),
                        makeRandomWanderTask()
                ),
                MemoryModuleType.AVOID_TARGET
        );
    }

    public static void updateActivities(BarnacleEntity barnacle) {
        barnacle.getBrain().setActiveActivityToFirstValid(ImmutableList.of(
                Activity.FIGHT,
                Activity.AVOID,
                FriendsAndFoesActivities.BARNACLE_HIDE.get(),
                Activity.IDLE
        ));
    }

    private static RunOne<BarnacleEntity> makeRandomWanderTask() {
        return new RunOne(
                ImmutableList.of(
                        Pair.of(RandomStroll.swim(0.5F), 2),
                        Pair.of(SetWalkTargetFromLookTarget.create(0.5F, 3), 1),
                        Pair.of(new DoNothing(60, 120), 2)
                )
        );
    }

    private static BehaviorControl<BarnacleEntity> makeStartAttackingTask() {

        return StartAttacking.create(barnacle -> findNearestValidAttackTarget((ServerLevel) barnacle.level(), barnacle));

    }

    private static BehaviorControl<BarnacleEntity> makeStopAttackingTask() {
        return StopAttackingIfTargetInvalid.create(BarnacleBrain::shouldStopAttacking, BarnacleBrain::onStopAttacking, true);
    }

    private static Optional<? extends LivingEntity> findNearestValidAttackTarget(ServerLevel world, BarnacleEntity barnacle) {
        Brain<BarnacleEntity> brain = barnacle.getBrain();
        Optional<LivingEntity> angryAt = BehaviorUtils.getLivingEntityFromUUIDMemory(barnacle, MemoryModuleType.ANGRY_AT)

                .filter(entity -> Sensor.isEntityAttackableIgnoringLineOfSight(barnacle, entity))

                .filter(BarnacleEntity::isInWaterOrBoat);

        if (angryAt.isPresent()) {
            return angryAt;
        }

        Optional<Player> nearestVisibleAttackablePlayer = brain.getMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER);

        if (nearestVisibleAttackablePlayer.isPresent() && barnacle.isValidTentacleTarget(nearestVisibleAttackablePlayer.get())) {
            return nearestVisibleAttackablePlayer;
        }

        return brain.getMemory(MemoryModuleType.NEAREST_ATTACKABLE);
    }

    private static boolean shouldStopAttacking(LivingEntity target) {
        return !BarnacleEntity.isInWaterOrBoat(target);
    }

    private static void onStopAttacking(BarnacleEntity barnacle, LivingEntity target) {
        if (isPrey(target)) {
            setHuntingCooldown(barnacle);
        }
    }

    public static boolean isPrey(LivingEntity entity) {
        return VersionedEntity.isEntityType(entity, FriendsAndFoesTags.BARNACLE_PREY);
    }

    public static void onHurt(BarnacleEntity barnacle) {
        if (barnacle.hasTentacleTarget()) {
            setTentacleAttackCooldown(barnacle);
        }
    }

    public static void setAngerTarget(ServerLevel world, BarnacleEntity barnacle, LivingEntity target) {

        if (Sensor.isEntityAttackableIgnoringLineOfSight(barnacle, target)) {

            barnacle.getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
            barnacle.getBrain().setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, target.getUUID(), 400L);
        }
    }

    public static void setTentacleAttackCooldown(BarnacleEntity barnacle) {
        barnacle.getBrain().setMemory(FriendsAndFoesMemoryModuleTypes.BARNACLE_TENTACLE_ATTACK_COOLDOWN.get(), TENTACLE_ATTACK_COOLDOWN.sample(barnacle.getRandom()));
    }

    public static void setTentacleAttackRetryCooldown(BarnacleEntity barnacle) {
        barnacle.getBrain().setMemory(FriendsAndFoesMemoryModuleTypes.BARNACLE_TENTACLE_ATTACK_COOLDOWN.get(), TENTACLE_ATTACK_RETRY_COOLDOWN.sample(barnacle.getRandom()));
    }

    public static void setHuntingCooldown(BarnacleEntity barnacle) {
        barnacle.getBrain().setMemoryWithExpiry(MemoryModuleType.HAS_HUNTING_COOLDOWN, true, 2400L);
    }

    public static void setHidingSpotLocatingCooldown(BarnacleEntity barnacle) {
        barnacle.getBrain().setMemory(FriendsAndFoesMemoryModuleTypes.BARNACLE_HIDING_SPOT_LOCATING_COOLDOWN.get(), HIDING_SPOT_LOCATING_COOLDOWN.sample(barnacle.getRandom()));
    }
}
