package com.haugen.redux.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * First Redux AI prototype: zombies temporarily retreat from nearby lit campfires.
 * This intentionally does not implement group courage yet.
 */
public final class ZombieAvoidCampfireGoal extends Goal {
    private static final int SEARCH_RADIUS = 5;
    private static final int SEARCH_VERTICAL = 2;
    private static final double DESIRED_DISTANCE = 7.0;
    private static final double SPEED = 1.1;
    private static final int MAX_RETREAT_TICKS = 45;

    private final Zombie zombie;
    private BlockPos campfire;
    private int retreatTicks;

    public ZombieAvoidCampfireGoal(Zombie zombie) {
        this.zombie = zombie;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (zombie.tickCount % 20 != 0) {
            return false;
        }
        campfire = findNearestLitCampfire();
        return campfire != null;
    }

    @Override
    public boolean canContinueToUse() {
        return campfire != null
                && retreatTicks < MAX_RETREAT_TICKS
                && isLitCampfire(campfire)
                && zombie.distanceToSqr(Vec3.atCenterOf(campfire)) < DESIRED_DISTANCE * DESIRED_DISTANCE;
    }

    @Override
    public void start() {
        retreatTicks = 0;
        flee();
    }

    @Override
    public void tick() {
        retreatTicks++;
        if (retreatTicks % 12 == 0) {
            flee();
        }
    }

    @Override
    public void stop() {
        campfire = null;
        zombie.getNavigation().stop();
    }

    private void flee() {
        if (campfire == null) return;

        Vec3 away = zombie.position().subtract(Vec3.atCenterOf(campfire));
        away = new Vec3(away.x, 0, away.z);
        if (away.lengthSqr() < 0.01) {
            // Avoid undefined movement when standing exactly on the campfire.
            away = new Vec3(1, 0, 0);
        }
        away = away.normalize().scale(DESIRED_DISTANCE);
        zombie.getNavigation().moveTo(
                zombie.getX() + away.x,
                zombie.getY(),
                zombie.getZ() + away.z,
                SPEED
        );
    }

    private BlockPos findNearestLitCampfire() {
        BlockPos origin = zombie.blockPosition();
        BlockPos closest = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -SEARCH_VERTICAL; y <= SEARCH_VERTICAL; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    if (!isLitCampfire(pos)) continue;
                    double distance = zombie.distanceToSqr(Vec3.atCenterOf(pos));
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        closest = pos.immutable();
                    }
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
