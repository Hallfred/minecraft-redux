package com.haugen.redux.entity.base;

import com.haugen.redux.entity.EndEnderman;
import com.haugen.redux.entity.EndIslandsEnderman;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animation.AnimationState;

/** Matches each authored gait's cycle length and stride to distance traveled. */
public final class EndermanMovementAnimation {
    private EndermanMovementAnimation() {}

    public static void updateSpeed(AnimationState<?> state, Entity entity, boolean running) {
        if (!state.isMoving()) {
            state.getController().setAnimationSpeed(1);
            return;
        }

        double cycleTicks = running ? 14.4 : 32;
        double stride = 1.5;
        if (entity instanceof EndEnderman) {
            cycleTicks = 16;
            stride = 2.4;
        } else if (entity instanceof EndIslandsEnderman) {
            stride = 2.1;
        }

        double distance = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        // Ignore teleport-sized jumps; they are not locomotion.
        state.getController().setAnimationSpeed(Math.min(distance, 1) * cycleTicks / stride);
    }
}
