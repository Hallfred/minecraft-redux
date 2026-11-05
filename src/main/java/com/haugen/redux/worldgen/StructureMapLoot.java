package com.haugen.redux.worldgen;

import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

/** Carries chest/vault loot policy through nested tables without retaining world state. */
public final class StructureMapLoot {
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    public interface Scope extends AutoCloseable { @Override void close(); }
    private static final Scope UNCHANGED = () -> {};
    private static final Scope RESET = ACTIVE::remove;

    public static Scope begin(LootContextParamSet parameters) {
        if (parameters != LootContextParamSets.CHEST || active()) return UNCHANGED;
        ACTIVE.set(true);
        return RESET;
    }

    public static boolean active() {
        return Boolean.TRUE.equals(ACTIVE.get());
    }

    private StructureMapLoot() {}
}
