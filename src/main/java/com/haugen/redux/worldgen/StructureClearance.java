package com.haugen.redux.worldgen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;

/** A decoration-pass reservation, never a global cache of worlds/chunks or a change to player building. */
public final class StructureClearance {
    private static final ThreadLocal<Reservation> CURRENT = new ThreadLocal<>();

    private static final class Reservation {
        final WorldGenLevel world;
        final List<BoundingBox> buildings;
        final List<BoundingBox> villagePlots;
        final List<BoundingBox> villageRoads;
        int featureDepth;
        int treeDepth;
        Reservation(WorldGenLevel world, List<BoundingBox> buildings, List<BoundingBox> villagePlots, List<BoundingBox> villageRoads) {
            this.world = world; this.buildings = List.copyOf(buildings);
            this.villagePlots = List.copyOf(villagePlots); this.villageRoads = List.copyOf(villageRoads);
        }
    }

    public interface Scope extends AutoCloseable { @Override void close(); }

    public static Scope reserve(WorldGenLevel world, List<BoundingBox> buildings) {
        return reserve(world,buildings,List.of(),List.of());
    }

    public static Scope reserve(WorldGenLevel world, List<BoundingBox> buildings, List<BoundingBox> villagePlots, List<BoundingBox> villageRoads) {
        var previous = CURRENT.get();
        CURRENT.set(new Reservation(world, buildings, villagePlots, villageRoads));
        return () -> { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); };
    }

    public static Scope begin(WorldGenLevel world, ChunkPos center, StructureManager manager) {
        if (!(world instanceof WorldGenRegion region) || !manager.shouldGenerateStructures()) return () -> {};
        var buildings = new ArrayList<BoundingBox>();
        var villagePlots = new ArrayList<BoundingBox>();
        var villageRoads = new ArrayList<BoundingBox>();
        var registry = world.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var visited = new HashSet<StructureStart>();
        var area = new BoundingBox(center.getMinBlockX() - 18, world.getMinBuildHeight(), center.getMinBlockZ() - 18,
                center.getMaxBlockX() + 18, world.getMaxBuildHeight() - 1, center.getMaxBlockZ() + 18);
        // Only read dependency chunks already supplied to this generation region. No full-chunk loads.
        for (int x = center.x - 1; x <= center.x + 1; x++) for (int z = center.z - 1; z <= center.z + 1; z++) {
            if (!region.hasChunk(x, z)) continue;
            var chunk = region.getChunk(x, z, ChunkStatus.EMPTY);
            for (var entry : chunk.getAllReferences().entrySet()) for (long packed : entry.getValue()) {
                var startChunk = new ChunkPos(packed);
                if (!region.hasChunk(startChunk.x, startChunk.z)) continue;
                var start = region.getChunk(startChunk.x, startChunk.z, ChunkStatus.EMPTY).getStartForStructure(entry.getKey());
                if (start == null || !start.isValid() || !visited.add(start)) continue;
                boolean village = StructureTerrain.site(registry.getKey(entry.getKey()),entry.getKey()) == StructureTerrain.Site.VILLAGE;
                for (var piece : start.getPieces()) {
                    if (piece instanceof PoolElementStructurePiece pool && pool.getElement() instanceof FeaturePoolElement) continue;
                    // The start box includes terrain blending and empty space between buildings.
                    var box = piece.getBoundingBox().inflatedBy(1);
                    if (box.intersects(area)) buildings.add(box);
                    if (village && piece instanceof PoolElementStructurePiece pool && piece.getBoundingBox().inflatedBy(4).intersects(area)) {
                        boolean road = StructurePieceRoles.piece(piece, true) == StructurePieceRoles.Role.ROAD;
                        (road ? villageRoads : villagePlots).add(piece.getBoundingBox());
                    }
                }
            }
        }
        return buildings.isEmpty() && villagePlots.isEmpty() && villageRoads.isEmpty() ? () -> {} : reserve(world, buildings,villagePlots,villageRoads);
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
        // A small buffer for large features; ground cover can grow right up to the walls.
        for (var box : reservation.buildings) if (pos.getX() >= box.minX() - 2 && pos.getX() <= box.maxX() + 2
                && pos.getZ() >= box.minZ() - 2 && pos.getZ() <= box.maxZ() + 2
                && pos.getY() >= box.minY() - 2 && pos.getY() <= box.maxY() + 2) return true;
        return false;
    }

    public static boolean blocksOrigin(WorldGenLevel world, BlockPos pos, ConfiguredFeature<?, ?> feature) {
        var type = feature.feature();
        if (treeFeature(feature) && blocksTreeOrigin(world,pos)) return true;
        // Patch wrappers must reach their individual plant placements. Writes still protect buildings.
        if (type == Feature.FLOWER || type == Feature.NO_BONEMEAL_FLOWER || type == Feature.RANDOM_PATCH || type == Feature.SIMPLE_BLOCK) return false;
        return blocksOrigin(world, pos);
    }

    static double landformWeight(WorldGenLevel world, BlockPos pos) {
        var reservation = CURRENT.get();
        if (reservation == null || reservation.world != world) return 1;
        double weight = 1;
        for (var box : reservation.buildings) {
            if (pos.getY() < box.minY() - 12 || pos.getY() > box.maxY() + 12) continue;
            int dx = Math.max(box.minX() - pos.getX(), pos.getX() - box.maxX());
            int dz = Math.max(box.minZ() - pos.getZ(), pos.getZ() - box.maxZ());
            weight = Math.min(weight, LandscapeNoise.smooth(2, 12, Math.max(dx, dz)));
        }
        return weight;
    }

    public static boolean protects(WorldGenLevel world, BlockPos pos, BlockState replacement) {
        var reservation = CURRENT.get();
        if (reservation != null && reservation.world == world
                && (reservation.treeDepth > 0 || reservation.featureDepth > 0 && treeBlock(replacement))
                && villageColumn(reservation,pos,1,1)) return true;
        if (!protects(world, pos)) return false;
        boolean groundCover = replacement.is(Blocks.SHORT_GRASS) || replacement.is(Blocks.TALL_GRASS)
                || replacement.is(Blocks.FERN) || replacement.is(Blocks.LARGE_FERN) || replacement.is(Blocks.DEAD_BUSH)
                || replacement.is(Blocks.BROWN_MUSHROOM) || replacement.is(Blocks.RED_MUSHROOM)
                || replacement.is(BlockTags.SMALL_FLOWERS) || replacement.is(BlockTags.TALL_FLOWERS);
        return !groundCover || !world.isEmptyBlock(pos);
    }

    /** Tree roots need horizontal clearance even when terrain-matching roads move vertically. */
    public static boolean blocksTreeOrigin(WorldGenLevel world, BlockPos pos) {
        var reservation = CURRENT.get();
        return reservation != null && reservation.world == world && villageColumn(reservation,pos,4,2);
    }

    public static boolean blocksVillageRoad(WorldGenLevel world, BlockPos pos) {
        var reservation = CURRENT.get();
        if (reservation == null || reservation.world != world) return false;
        for (var plot : reservation.villagePlots) if (column(plot,pos,0)) return true;
        return false;
    }

    static boolean blocksAncientRoute(WorldGenLevel world, BlockPos pos) {
        var reservation = CURRENT.get();
        if (reservation == null || reservation.world != world) return false;
        for (var box : reservation.buildings) if (box.isInside(pos)) return true;
        return villageColumn(reservation, pos, 0, 0);
    }

    public static <T> T treeFeature(WorldGenLevel world, ConfiguredFeature<?,?> feature, Supplier<T> action) {
        var reservation = CURRENT.get();
        if (reservation == null || reservation.world != world || !treeFeature(feature)) return action.get();
        reservation.treeDepth++;
        try { return action.get(); }
        finally { reservation.treeDepth--; }
    }

    private static boolean treeFeature(ConfiguredFeature<?,?> feature) {
        return feature.feature() == Feature.TREE || feature.feature() == Feature.HUGE_BROWN_MUSHROOM || feature.feature() == Feature.HUGE_RED_MUSHROOM;
    }

    private static boolean treeBlock(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(Blocks.MUSHROOM_STEM)
                || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.BROWN_MUSHROOM_BLOCK);
    }

    private static boolean villageColumn(Reservation reservation,BlockPos pos,int plotMargin,int roadMargin) {
        for (var box : reservation.villagePlots) if (column(box,pos,plotMargin)) return true;
        for (var box : reservation.villageRoads) if (column(box,pos,roadMargin)) return true;
        return false;
    }

    private static boolean column(BoundingBox box,BlockPos pos,int margin) {
        return pos.getX() >= box.minX()-margin && pos.getX() <= box.maxX()+margin
                && pos.getZ() >= box.minZ()-margin && pos.getZ() <= box.maxZ()+margin;
    }

    private StructureClearance() {}
}
