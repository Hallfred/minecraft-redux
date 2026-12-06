package com.haugen.redux.entity.ai.goal;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;

public final class ShadowSuspiciousPlayerGoal extends Goal {
    private static final int RANGE = 12;
    private static final int REVIEW_INTERVAL = 20;
    private static final int SUSPICIOUS_REPUTATION = -10;
    private static final double STANDOFF_DISTANCE_SQUARED = 16.0;

    private final IronGolem golem;
    private ServerPlayer suspect;
    private long nextReview;

    public ShadowSuspiciousPlayerGoal(IronGolem golem) {
        this.golem = golem;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(golem.level() instanceof ServerLevel level) || golem.isPlayerCreated()
                || golem.getTarget() != null || level.getGameTime() < nextReview) return false;
        nextReview = level.getGameTime() + REVIEW_INTERVAL;
        if (!level.isVillage(golem.blockPosition())) return false;

        var area = golem.getBoundingBox().inflate(RANGE, 4, RANGE);
        var nearbyVillagers = level.getEntitiesOfClass(Villager.class, area, Villager::isAlive);
        if (nearbyVillagers.isEmpty()) return false;

        double nearestDistance = RANGE * RANGE;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, this::canShadow)) {
            double distance = golem.distanceToSqr(player);
            if (distance < nearestDistance && level.isVillage(player.blockPosition())
                    && golem.getSensing().hasLineOfSight(player)
                    && nearbyVillagers.stream().anyMatch(villager -> distrusts(villager, player))) {
                nearestDistance = distance;
                suspect = player;
            }
        }
        return suspect != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (golem.getTarget() != null || suspect == null || !canShadow(suspect)
                || golem.distanceToSqr(suspect) > RANGE * RANGE) return false;

        ServerLevel level = suspect.serverLevel();
        if (level.getGameTime() < nextReview) return true;
        nextReview = level.getGameTime() + REVIEW_INTERVAL;
        if (!level.isVillage(golem.blockPosition()) || !level.isVillage(suspect.blockPosition())
                || !golem.getSensing().hasLineOfSight(suspect)) return false;
        var area = golem.getBoundingBox().inflate(RANGE, 4, RANGE);
        if (level.getEntitiesOfClass(Villager.class, area, villager -> distrusts(villager, suspect)).isEmpty()) {
            return false;
        }
        updatePath();
        return true;
    }

    @Override
    public void start() {
        updatePath();
    }

    @Override
    public void tick() {
        golem.getLookControl().setLookAt(suspect);
        if (golem.distanceToSqr(suspect) <= STANDOFF_DISTANCE_SQUARED) golem.getNavigation().stop();
    }

    @Override
    public void stop() {
        suspect = null;
        golem.getNavigation().stop();
    }

    private boolean canShadow(ServerPlayer player) {
        return player.isAlive() && player.level() == golem.level() && !player.isCreative() && !player.isSpectator();
    }

    private boolean distrusts(Villager villager, ServerPlayer player) {
        return villager.isAlive() && villager.distanceToSqr(player) <= RANGE * RANGE
                && villager.getPlayerReputation(player) <= SUSPICIOUS_REPUTATION;
    }

    private void updatePath() {
        if (golem.distanceToSqr(suspect) > STANDOFF_DISTANCE_SQUARED) {
            golem.getNavigation().moveTo(suspect, 0.75);
        }
    }
}
