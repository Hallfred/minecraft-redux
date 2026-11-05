package com.haugen.redux.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.function.Predicate;

/** Queries that stop traversing entity sections once a caller's threshold is satisfied. */
public final class EntityQueries {
    public static <T extends Entity> boolean hasAtLeast(ServerLevel level, Class<T> type, AABB box, int count) {
        return hasAtLeast(level, type, box, EntitySelector.NO_SPECTATORS, count);
    }

    public static <T extends Entity> boolean hasAtLeast(ServerLevel level, Class<T> type, AABB box,
                                                      Predicate<? super T> predicate, int count) {
        if (count <= 0) return true;
        var found = new ArrayList<T>(Math.min(count, 16));
        level.getEntities(EntityTypeTest.forClass(type), box, predicate, found, count);
        return found.size() >= count;
    }

    private EntityQueries() {}
}
