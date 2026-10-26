package com.haugen.redux.content.wood;

import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * Add a family here once; providers and creative tabs consume the same ordered catalog.
 */
public final class WoodContent {
    private static final List<WoodSet> SETS = new ArrayList<>();

    public static final WoodSet PALM = add(WoodSet.registerBasic("palm", "Palm"));
    public static final CypressTree CYPRESS = new CypressTree();

    private WoodContent() {
    }

    private static WoodSet add(WoodSet set) {
        SETS.add(set);
        return set;
    }

    public static List<WoodSet> sets() {
        return List.copyOf(SETS);
    }

    public static void register() {
        CYPRESS.register();
        var fire = FlammableBlockRegistry.getDefaultInstance();
        for (WoodSet set : SETS) {
            // Existing Palm behavior is preserved; new full families use normal wood fire rules.
            if (set.shapes().isEmpty()) continue;
            fire.add(set.log(), 5, 5);
            fire.add(set.planks(), 5, 20);
            for (var entry : set.shapes().entrySet()) {
                switch (entry.getKey()) {
                    case STAIRS, SLAB, FENCE, FENCE_GATE -> fire.add(entry.getValue(), 5, 20);
                    default -> {
                    }
                }
            }
        }
    }
}
