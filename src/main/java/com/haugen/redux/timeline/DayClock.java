package com.haugen.redux.timeline;

import net.minecraft.world.level.Level;

public final class DayClock {
    public static final int TICKS_PER_STEP = 3;
    public static final int PERIOD = Level.TICKS_PER_DAY * TICKS_PER_STEP;

    public static boolean advances(long gameTime) {
        // Game time is incremented first and is synchronized alongside day time.
        return gameTime % TICKS_PER_STEP == 0;
    }

    public static long trackTick(Level level) {
        return Math.floorMod(level.getDayTime(), Level.TICKS_PER_DAY) * TICKS_PER_STEP;
    }

    private DayClock() {}
}
