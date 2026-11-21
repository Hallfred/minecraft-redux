package com.haugen.redux.content.drop;

import net.minecraft.world.level.Level;

public final class PaleGardenDaylight {
    private PaleGardenDaylight() {}

    public static boolean isNight(Level level) {
        long dayTime = Math.floorMod(level.getDayTime(), 24000L);
        return !level.dimensionType().hasFixedTime() && dayTime >= 12600 && dayTime < 23400;
    }
}
