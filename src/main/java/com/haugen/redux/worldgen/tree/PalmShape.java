package com.haugen.redux.worldgen.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.util.LinkedHashSet;
import java.util.Set;

/** Shared geometry for obstruction checks and placement. */
public final class PalmShape {
    private PalmShape() {}

    public static Set<BlockPos> leaves(BlockPos center) {
        Set<BlockPos> result = new LinkedHashSet<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) result.add(center.offset(x, 0, z));
        }
        result.add(center.above());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            result.add(center.above().relative(direction));
            for (int distance = 2; distance <= 4; distance++) {
                result.add(center.relative(direction, distance));
            }
            // Keep the leaf directly above the hanging tip for face connectivity.
            result.add(center.relative(direction, 4).below());
        }
        return result;
    }
}
