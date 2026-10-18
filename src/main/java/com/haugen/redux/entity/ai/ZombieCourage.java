package com.haugen.redux.entity.ai;

import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.AABB;

/**
 * Lightweight local group-confidence calculation. This class doesn't alter any
 * entity's target: it only answers whether a zombie is willing to disregard fire.
 */
public final class ZombieCourage {
    // Counts OTHER zombies, not the evaluating zombie.
    public static final int BECOME_BRAVE_ALLIES = 3;   // 4 zombies in total
    public static final int BECOME_CAUTIOUS_ALLIES = 1; // 1 or 2 zombies in total
    public static final double ALLY_RADIUS = 8.0;
    private static final double ALLY_VERTICAL_RANGE = 3.0;

    private ZombieCourage() {}

    public static int countNearbyAllies(Zombie zombie) {
        AABB search = zombie.getBoundingBox().inflate(ALLY_RADIUS, ALLY_VERTICAL_RANGE, ALLY_RADIUS);
        // Exclude the caller, dead mobs, and other zombie variants. This first
        // iteration deliberately keeps group identity to the ordinary Zombie class.
        return zombie.level().getEntitiesOfClass(Zombie.class, search,
                other -> other != zombie && other.isAlive() && other.getType() == zombie.getType())
                .size();
    }

    /** Hysteresis: at intermediate group sizes, preserve the previous decision. */
    public static boolean updateBravery(boolean previouslyBrave, int nearbyAllies) {
        if (previouslyBrave) {
            return nearbyAllies > BECOME_CAUTIOUS_ALLIES;
        }
        return nearbyAllies >= BECOME_BRAVE_ALLIES;
    }
}
