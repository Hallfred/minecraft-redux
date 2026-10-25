package com.haugen.redux.entity.ai.brain.task.wildfire;

import com.google.common.collect.ImmutableMap;
import com.haugen.redux.compat.version.VersionedEntity;
import com.haugen.redux.compat.version.VersionedEntitySpawnReason;
import com.haugen.redux.compat.version.VersionedEntityType;
import com.haugen.redux.entity.BlazeEntityAccess;
import com.haugen.redux.entity.WildfireEntity;
import com.haugen.redux.entity.ai.brain.WildfireBrain;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;

public final class WildfireSummonBlazeTask extends Behavior<WildfireEntity> {
    public final static int MIN_BLAZES_TO_BE_SUMMONED = 1;
    private final static int SUMMON_BLAZES_DURATION = 20;
    private final static int MAX_BLAZES_TO_BE_SUMMONED = 2;
    private LivingEntity attackTarget;
    private int summonedBlazesCount;

    public WildfireSummonBlazeTask() {
        super(ImmutableMap.of(
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT,
                FriendsAndFoesMemoryModuleTypes.WILDFIRE_SUMMON_BLAZE_COOLDOWN.get(), MemoryStatus.VALUE_ABSENT
        ), SUMMON_BLAZES_DURATION);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, WildfireEntity wildfire) {
        var attackTarget = wildfire.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);

        if (
                attackTarget == null
                        || !attackTarget.isAlive()
                        || (
                        attackTarget instanceof Player
                                && (
                                attackTarget.isSpectator()
                                        || ((Player) attackTarget).isCreative()
                        )
                )
                        || wildfire.getSummonedBlazesCount() == WildfireEntity.MAXIMUM_SUMMONED_BLAZES_COUNT
        ) {
            WildfireBrain.setSummonBlazeCooldown(wildfire);
            return false;
        }

        this.attackTarget = attackTarget;

        return true;
    }

    @Override
    protected void start(ServerLevel world, WildfireEntity wildfire, long time) {
        wildfire.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        wildfire.getNavigation().stop();

        BehaviorUtils.lookAtEntity(wildfire, this.attackTarget);
        wildfire.getLookControl().setLookAt(this.attackTarget);

        WildfireBrain.setAttackTarget(wildfire, this.attackTarget);

        this.summonedBlazesCount = 0;
    }

    @Override
    protected boolean canStillUse(ServerLevel world, WildfireEntity wildfire, long time) {
        return this.summonedBlazesCount == 0;
    }

    @Override
    protected void tick(ServerLevel world, WildfireEntity wildfire, long time) {
        BehaviorUtils.lookAtEntity(wildfire, this.attackTarget);

        ServerLevel serverWorld = (ServerLevel) wildfire.level();
        int blazesToBeSummoned = Math.max(0, wildfire.getRandom().nextIntBetweenInclusive(MIN_BLAZES_TO_BE_SUMMONED, MAX_BLAZES_TO_BE_SUMMONED) - wildfire.getSummonedBlazesCount());

        if (blazesToBeSummoned > 0) {
            wildfire.playSummonBlazeSound();
        }

        for (int i = 0; i < blazesToBeSummoned; i++) {
            BlockPos blockPos = wildfire.blockPosition().offset(
                    -2 + wildfire.getRandom().nextInt(5),
                    1,
                    -2 + wildfire.getRandom().nextInt(5)
            );
            Blaze blaze = VersionedEntityType.BLAZE.create(serverWorld);
            VersionedEntity.moveTo(blaze, blockPos, 0.0F, 0.0F);
            blaze.setTarget(this.attackTarget);
            ((BlazeEntityAccess) blaze).friendsandfoes_setWildfire(wildfire);
            blaze.finalizeSpawn(serverWorld, serverWorld.getCurrentDifficultyAt(blockPos), VersionedEntitySpawnReason.MOB_SUMMONED, null);
            serverWorld.addFreshEntityWithPassengers(blaze);

            this.summonedBlazesCount++;
            wildfire.setSummonedBlazesCount(wildfire.getSummonedBlazesCount() + 1);
        }
    }

    @Override
    protected void stop(ServerLevel world, WildfireEntity wildfire, long time) {
        WildfireBrain.setSummonBlazeCooldown(wildfire);
    }
}
