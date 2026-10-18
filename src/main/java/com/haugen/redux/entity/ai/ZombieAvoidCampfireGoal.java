package com.haugen.redux.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Redux v0.3: retreat from lit campfires, unless nearby zombies provide courage.
 * The MOVE flag ensures vanilla chasing and this retreat don't navigate concurrently.
 * Group courage is evaluated periodically, with separate brave/cautious thresholds.
 */
public final class ZombieAvoidCampfireGoal extends Goal {
    private static final int SEARCH_RADIUS = 6;
    private static final int SEARCH_VERTICAL = 2;
    private static final double ENTER_DISTANCE = 5.0;
    private static final double EXIT_DISTANCE = 8.0;
    private static final double SPEED = 1.1;
    private static final int SCAN_INTERVAL = 10;
    private static final int REPATH_INTERVAL = 18;
    private static final int MAX_RETREAT_TICKS = 120;
    private static final int RETRY_COOLDOWN = 30;
    private static final int COURAGE_SCAN_INTERVAL = 10;

    private final Zombie zombie;
    private BlockPos campfire;
    private int ticksRetreating;
    private int nextRepathTick;
    private int cooldownUntilTick;
    private boolean pathAvailable;
    private boolean braveAroundFire;
    private int lastCourageScanTick = Integer.MIN_VALUE;

    public ZombieAvoidCampfireGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        // The goal selector checks canUse repeatedly. Rate-limit the block scan.
        if (zombie.tickCount < cooldownUntilTick || zombie.tickCount % SCAN_INTERVAL != 0) {
            return false;
        }
        BlockPos found = findNearestLitCampfire();
        if (found == null) return false;
        if (distanceSquaredToFire(found) >= ENTER_DISTANCE * ENTER_DISTANCE) return false;
        updateCourageIfDue();
        if (braveAroundFire) return false;
        campfire = found;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        updateCourageIfDue();
        return !braveAroundFire
                && campfire != null
                && ticksRetreating < MAX_RETREAT_TICKS
                && isLitCampfire(campfire)
                && distanceSquaredToFire(campfire) < EXIT_DISTANCE * EXIT_DISTANCE;
    }

    @Override
    public void start() {
        ticksRetreating = 0;
        nextRepathTick = 0;
        pathAvailable = attemptRetreatPath();
    }

    @Override
    public void tick() {
        ticksRetreating++;
        // Commit to the chosen path. Only recalculate when it ends or gets stuck,
        // and never on every tick. This prevents flicker in the presence of a target.
        if (ticksRetreating >= nextRepathTick && zombie.getNavigation().isDone()) {
            pathAvailable = attemptRetreatPath();
            nextRepathTick = ticksRetreating + REPATH_INTERVAL;
        }
    }

    @Override
    public void stop() {
        // Release navigation completely so normal target goals can take over.
        zombie.getNavigation().stop();
        campfire = null;
        // A short cooldown limits thrashing if a chase repeatedly re-enters the zone.
        cooldownUntilTick = zombie.tickCount + (pathAvailable ? 10 : RETRY_COOLDOWN);
    }

    private void updateCourageIfDue() {
        // Only poll allies every 10 ticks. Staggering by entity age avoids a
        // world scan on each AI tick. The hysteresis prevents quick flip-flops.
        if (lastCourageScanTick != Integer.MIN_VALUE
                && zombie.tickCount - lastCourageScanTick < COURAGE_SCAN_INTERVAL) return;
        lastCourageScanTick = zombie.tickCount;
        int allies = ZombieCourage.countNearbyAllies(zombie);
        braveAroundFire = ZombieCourage.updateBravery(braveAroundFire, allies);
    }

    private boolean attemptRetreatPath() {
        if (campfire == null) return false;
        Vec3 center = Vec3.atCenterOf(campfire);
        Vec3 offset = zombie.position().subtract(center);
        Vec3 horizontal = new Vec3(offset.x, 0.0, offset.z);
        if (horizontal.lengthSqr() < 0.01) {
            double angle = zombie.getRandom().nextDouble() * Math.PI * 2;
            horizontal = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
        }
        // Place the goal OUTSIDE the exit radius relative to the campfire,
        // not an arbitrary distance beyond the current zombie position.
        Vec3 direction = horizontal.normalize();
        double reach = EXIT_DISTANCE + 1.5;
        double x = center.x + direction.x * reach;
        double z = center.z + direction.z * reach;
        return zombie.getNavigation().moveTo(x, zombie.getY(), z, SPEED);
    }

    private double distanceSquaredToFire(BlockPos fire) {
        Vec3 delta = zombie.position().subtract(Vec3.atCenterOf(fire));
        // Horizontal measurement better matches navigation on uneven terrain.
        return delta.x * delta.x + delta.z * delta.z;
    }

    private BlockPos findNearestLitCampfire() {
        BlockPos origin = zombie.blockPosition();
        BlockPos closest = null;
        double bestDistance = ENTER_DISTANCE * ENTER_DISTANCE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -SEARCH_VERTICAL; y <= SEARCH_VERTICAL; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    double distance = distanceSquaredToFire(pos);
                    if (distance >= bestDistance || !isLitCampfire(pos)) continue;
                    bestDistance = distance;
                    closest = pos.immutable();
                }
            }
        }
        return closest;
    }

    private boolean isLitCampfire(BlockPos pos) {
        BlockState state = zombie.level().getBlockState(pos);
        return state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
    }
}
