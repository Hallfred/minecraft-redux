package com.haugen.redux.content.stone;

import java.util.ArrayList;
import java.util.List;

/**
 * Expansion catalog. New declarations use add(StoneSet.register("limestone", "Limestone")).
 */
public final class StoneContent {
    private static final List<StoneSet> SETS = new ArrayList<>();

    private StoneContent() {
    }

    private static StoneSet add(StoneSet set) {
        SETS.add(set);
        return set;
    }

    public static List<StoneSet> sets() {
        return List.copyOf(SETS);
    }

    public static void register() {
        // Initialize all declared sets before the registries freeze.
    }
}
