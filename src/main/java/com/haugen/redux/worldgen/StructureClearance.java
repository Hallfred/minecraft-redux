package com.haugen.redux.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;

/** A decoration-pass reservation, never a global cache of worlds/chunks or a change to player building. */
public final class StructureClearance {
    private static final ThreadLocal<Reservation> CURRENT = new ThreadLocal<>();

    private static final class Reservation {
        final WorldGenLevel world;
        final List<BoundingBox> buildings;
        int featureDepth;
        Reservation(WorldGenLevel world, List<BoundingBox> buildings) {
            this.world = world; this.buildings = List.copyOf(buildings);
        }
    }

    public interface Scope extends AutoCloseable { @Override void close(); }

    public static Scope reserve(WorldGenLevel world, List<BoundingBox> buildings) {
        var previous = CURRENT.get();
        CURRENT.set(new Reservation(world, buildings));
        return () -> { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); };
    }

    public static Scope begin(WorldGenLevel world, ChunkPos center, StructureManager manager) {
        if (!(world instanceof WorldGenRegion region) || !manager.shouldGenerateStructures()) return () -> {};
        var buildings = new ArrayList<BoundingBox>();
        var visited = new HashSet<StructureStart>();
        // Only read dependency chunks already supplied to this generation region. No full-chunk loads.
        for (int x = center.x - 1; x <= center.x + 1; x++) for (int z = center.z - 1; z <= center.z + 1; z++) {
            if (!region.hasChunk(x, z)) continue;
            var chunk = region.getChunk(x, z, ChunkStatus.EMPTY);
            for (var entry : chunk.getAllReferences().entrySet()) for (long packed : entry.getValue()) {
                var startChunk = new ChunkPos(packed);
                if (!region.hasChunk(startChunk.x, startChunk.z)) continue;
                var start = region.getChunk(startChunk.x, startChunk.z, ChunkStatus.EMPTY).getStartForStructure(entry.getKey());
                if (start != null && start.isValid() && visited.add(start)) buildings.add(start.getBoundingBox().inflatedBy(3));
            }
        }
        return buildings.isEmpty() ? () -> {} : reserve(world, buildings);
    }

    public static <T> T biomeFeature(Supplier<T> action) {
        var reservation = CURRENT.get();
        if (reservation == null) return action.get();
        reservation.featureDepth++;
        try { return action.get(); }
        finally { reservation.featureDepth--; }
    }

    public static boolean protects(WorldGenLevel world, BlockPos pos) {
        var reservation = CURRENT.get();
        if (reservation == null || reservation.world != world || reservation.featureDepth == 0) return false;
        for (var box : reservation.buildings) if (box.isInside(pos)) return true;
        return false;
    }

    public static boolean blocksOrigin(WorldGenLevel world, BlockPos pos) {
        var reservation = CURRENT.get();
        if (reservation == null || reservation.world != world || reservation.featureDepth == 0) return false;
        // Skip whole trees/patches near the reservation as well as blocking encroaching writes.
        for (var box : reservation.buildings) if (pos.getX() >= box.minX() - 8 && pos.getX() <= box.maxX() + 8
                && pos.getZ() >= box.minZ() - 8 && pos.getZ() <= box.maxZ() + 8
                && pos.getY() >= box.minY() - 8 && pos.getY() <= box.maxY() + 8) return true;
        return false;
    }

    private StructureClearance() {}
}
