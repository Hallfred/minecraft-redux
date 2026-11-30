package com.haugen.redux.entity.ai.goal;

import com.haugen.redux.content.hearth.Hearth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public final class CampfireAvoidanceGoal extends Goal {
    private static final int CAMPFIRE_RADIUS = 12;
    private static final int HEARTH_RADIUS = 16;
    private static final int GROUP_SIZE = 6;
    private static final int SEARCH_INTERVAL = 20;
    private static final int PATH_UPDATE_INTERVAL = 10;
    private static final int SEARCH_VERTICAL_RANGE = 2;
    private static final double SPEED = 1.0;

    private final Mob mob;
    private long nextSearchTime;
    private long nextThreatCheck;
    private long nextPathUpdate;
    @Nullable private BlockPos firePos;
    private int fireRadius;
    private boolean threatActive;

    public CampfireAvoidanceGoal(Mob mob) {
        this.setFlags(EnumSet.of(Flag.MOVE));
        this.mob = mob;
        this.nextSearchTime = mob.level().getGameTime() + mob.getRandom().nextInt(SEARCH_INTERVAL);
    }

    @Override
    public boolean canUse() {
        long gameTime = mob.level().getGameTime();
        if (gameTime < nextSearchTime) return false;
        nextSearchTime = gameTime + SEARCH_INTERVAL;

        CampfireTarget target = findCampfire();
        if (target == null) return false;

        firePos = target.pos();
        fireRadius = target.radius();
        nextThreatCheck = 0;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        long gameTime = mob.level().getGameTime();
        if (gameTime >= nextThreatCheck) {
            nextThreatCheck = gameTime + PATH_UPDATE_INTERVAL;
            threatActive = isStillThreatening();
        }
        return threatActive;
    }

    @Override
    public void start() {
        nextPathUpdate = 0;
        tick();
    }

    @Override
    public void tick() {
        long gameTime = mob.level().getGameTime();
        if (gameTime < nextPathUpdate || !mob.getNavigation().isDone()) return;
        nextPathUpdate = gameTime + PATH_UPDATE_INTERVAL;
        moveAwayFromFire();
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        firePos = null;
        threatActive = false;
    }

    private CampfireTarget findCampfire() {
        if (!(mob.level() instanceof ServerLevel level)) return null;
        BlockPos origin = mob.blockPosition();
        CampfireTarget nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        int minChunkX = Math.floorDiv(origin.getX() - HEARTH_RADIUS, 16);
        int maxChunkX = Math.floorDiv(origin.getX() + HEARTH_RADIUS, 16);
        int minChunkZ = Math.floorDiv(origin.getZ() - HEARTH_RADIUS, 16);
        int maxChunkZ = Math.floorDiv(origin.getZ() + HEARTH_RADIUS, 16);

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) continue;

                for (BlockPos candidate : chunk.getBlockEntities().keySet()) {
                    if (Math.abs(candidate.getY() - origin.getY()) > SEARCH_VERTICAL_RANGE) continue;
                    var state = level.getBlockState(candidate);
                    if (!state.is(BlockTags.CAMPFIRES) || !state.getValue(CampfireBlock.LIT)) continue;

                    int radius = Hearth.isValid(level, candidate) ? HEARTH_RADIUS : CAMPFIRE_RADIUS;
                    double distance = mob.distanceToSqr(Vec3.atCenterOf(candidate));
                    if (distance > radius * radius || distance >= nearestDistance) continue;
                    if (isOverwhelmed(candidate, radius)) continue;

                    nearest = new CampfireTarget(candidate.immutable(), radius);
                    nearestDistance = distance;
                }
            }
        }
        return nearest;
    }

    private boolean isStillThreatening() {
        if (firePos == null || !mob.level().hasChunkAt(firePos)) return false;
        var state = mob.level().getBlockState(firePos);
        if (!state.is(BlockTags.CAMPFIRES) || !state.getValue(CampfireBlock.LIT)) return false;

        fireRadius = Hearth.isValid(mob.level(), firePos) ? HEARTH_RADIUS : CAMPFIRE_RADIUS;
        double distance = mob.distanceToSqr(Vec3.atCenterOf(firePos));
        return distance <= fireRadius * fireRadius && !isOverwhelmed(firePos, fireRadius);
    }

    private boolean isOverwhelmed(BlockPos campfirePos, int radius) {
        Vec3 center = Vec3.atCenterOf(campfirePos);
        AABB searchBox = new AABB(campfirePos).inflate(radius);
        int groupSize = 0;
        for (Mob nearby : mob.level().getEntitiesOfClass(Mob.class, searchBox,
                entity -> entity.isAlive() && entity.getType().is(EntityTypeTags.UNDEAD))) {
            if (nearby.distanceToSqr(center) <= radius * radius && ++groupSize >= GROUP_SIZE) return true;
        }
        return false;
    }

    private void moveAwayFromFire() {
        if (firePos == null) return;
        Vec3 center = Vec3.atCenterOf(firePos);
        Vec3 destination;
        if (mob instanceof PathfinderMob pathfinder) {
            destination = DefaultRandomPos.getPosAway(pathfinder, fireRadius + 8, 7, center);
        } else {
            double x = mob.getX() - center.x;
            double z = mob.getZ() - center.z;
            double length = Math.sqrt(x * x + z * z);
            if (length < 0.001) {
                double angle = mob.getRandom().nextDouble() * Math.PI * 2;
                x = Math.cos(angle);
                z = Math.sin(angle);
                length = 1;
            }
            destination = new Vec3(
                    center.x + x / length * (fireRadius + 5),
                    mob.getY(),
                    center.z + z / length * (fireRadius + 5)
            );
        }
        if (destination != null) mob.getNavigation().moveTo(destination.x, destination.y, destination.z, SPEED);
    }

    private record CampfireTarget(BlockPos pos, int radius) {
    }
}