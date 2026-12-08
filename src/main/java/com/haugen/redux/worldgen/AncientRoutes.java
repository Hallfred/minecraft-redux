package com.haugen.redux.worldgen;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.continent.ContinentalClimate;
import com.haugen.redux.worldgen.continent.ContinentalDensity;
import com.haugen.redux.worldgen.continent.ContinentalModel;
import com.haugen.redux.worldgen.processor.AncientPathProcessor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jetbrains.annotations.Nullable;

/** Previews landmark starts from seed and noise, then decorates only the chunk being generated. */
public final class AncientRoutes {
    public static final int REGION_CHUNKS = 64;
    private static final int EDGE_MARGIN = 40;
    private static final int MAX_CANDIDATES = 16;
    private static final int MIN_LENGTH = 180;
    private static final int MAX_LENGTH = 780;
    private static final long SALT = 0x4acd87e3ea70db91L;
    private static final TagKey<Structure> LANDMARKS = TagKey.create(Registries.STRUCTURE, MinecraftRedux.id("ancient_path_landmarks"));

    private final ChunkGeneratorStructureState state;
    private final ChunkGenerator generator;
    private final RegistryAccess registries;
    private final StructureTemplateManager templates;
    private final LevelHeightAccessor heights;
    private final ContinentalModel model;
    private final SurfaceClimate surface;
    private final List<StructureSet> sets;
    private final LoadingCache<ChunkPos, Optional<Route>> regions = CacheBuilder.newBuilder()
            .maximumSize(128).build(CacheLoader.from(this::plan));

    private AncientRoutes(ChunkGeneratorStructureState state, ChunkGenerator generator, RegistryAccess registries,
                          StructureTemplateManager templates, LevelHeightAccessor heights, ContinentalModel model,
                          MultiNoiseBiomeSource biomes, List<StructureSet> sets) {
        this.state = state;
        this.generator = generator;
        this.registries = registries;
        this.templates = templates;
        this.heights = heights;
        this.model = model;
        this.surface = ContinentalClimate.seed(state.randomState().sampler()).surface(biomes);
        this.sets = sets;
    }

    @Nullable
    public static AncientRoutes create(ChunkGeneratorStructureState state, ChunkGenerator generator, RegistryAccess registries,
                                       StructureTemplateManager templates, LevelHeightAccessor heights) {
        var model = ContinentalDensity.model(state.randomState());
        if (model == null || !(generator.getBiomeSource() instanceof MultiNoiseBiomeSource biomes)) return null;
        var sets = state.possibleStructureSets().stream().map(Holder::value)
                .filter(set -> set.placement().getClass() == RandomSpreadStructurePlacement.class)
                .filter(set -> set.structures().stream().anyMatch(entry -> entry.structure().is(LANDMARKS)))
                .toList();
        return sets.isEmpty() ? null : new AncientRoutes(state, generator, registries, templates, heights, model, biomes, sets);
    }

    public Optional<Route> routeAt(ChunkPos chunk) {
        return regions.getUnchecked(new ChunkPos(Math.floorDiv(chunk.x, REGION_CHUNKS), Math.floorDiv(chunk.z, REGION_CHUNKS)));
    }

    public void pave(WorldGenRegion world, ChunkAccess chunk) {
        var route = routeAt(chunk.getPos()).orElse(null);
        if (route == null) return;
        var columns = route.paving().get(chunk.getPos().toLong());
        if (columns == null) return;
        for (var column : columns) {
            int x = column.getX() & 15, z = column.getZ() & 15;
            int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y < world.getSeaLevel() || y + 1 >= world.getMaxBuildHeight()) continue;
            if (steep(chunk, x, z, y)) continue;
            var pos = column.atY(y);
            if (StructureClearance.blocksAncientRoute(world, pos) || !AncientPathProcessor.canPave(world, pos)) continue;
            var block = switch ((int) (Mth.getSeed(column) ^ route.seed()) & 7) {
                case 0, 1, 2 -> Blocks.MOSSY_STONE_BRICKS;
                case 3, 4 -> Blocks.CRACKED_STONE_BRICKS;
                case 5 -> Blocks.MOSSY_COBBLESTONE;
                default -> Blocks.STONE_BRICKS;
            };
            world.setBlock(pos, block.defaultBlockState(), 2);
        }
        for (var marker : route.markers().getOrDefault(chunk.getPos().toLong(), List.of())) {
            decorate(world, chunk, marker);
        }
    }

    private static void decorate(WorldGenRegion world, ChunkAccess chunk, Marker marker) {
        var trail = marker.trail();
        int y = surfaceY(chunk, trail);
        if (!isPaving(world.getBlockState(trail.atY(y)))) return;

        var baseColumn = trail.relative(marker.side(), 2);
        int baseY = surfaceY(chunk, baseColumn);
        var base = baseColumn.atY(baseY);
        if (baseY < world.getSeaLevel() || baseY + 2 >= world.getMaxBuildHeight()
                || !AncientPathProcessor.canPave(world, base)) return;

        if (marker.cairn()) {
            if (Math.abs(baseY - y) > 1 || !clear(world, base.above(), 2)) return;
            world.setBlock(base.above(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
            world.setBlock(base.above(2), Blocks.COBBLESTONE_WALL.defaultBlockState(), 2);
            return;
        }

        // The short wall faces the downhill side and rises only to the paved grade.
        if (y - baseY < 1 || y - baseY > 2) return;
        var along = marker.side().getClockWise();
        for (int offset = -1; offset <= 1; offset++) {
            var column = baseColumn.relative(along, offset);
            var foot = column.atY(surfaceY(chunk, column));
            int rise = y - foot.getY();
            if (foot.getY() < world.getSeaLevel() || rise < 1 || rise > 2
                    || !AncientPathProcessor.canPave(world, foot) || !clear(world, foot.above(), rise)) return;
        }
        for (int offset = -1; offset <= 1; offset++) {
            var column = baseColumn.relative(along, offset);
            for (int height = surfaceY(chunk, column) + 1; height <= y; height++) {
                world.setBlock(column.atY(height), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
            }
        }
    }

    private static boolean clear(WorldGenRegion world, BlockPos bottom, int height) {
        for (int i = 0; i < height; i++) {
            var pos = bottom.above(i);
            if (!world.isEmptyBlock(pos) || StructureClearance.blocksAncientRoute(world, pos)) return false;
        }
        return true;
    }

    private static int surfaceY(ChunkAccess chunk, BlockPos column) {
        return chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, column.getX() & 15, column.getZ() & 15);
    }

    private static boolean isPaving(BlockState state) {
        return state.is(Blocks.STONE_BRICKS) || state.is(Blocks.CRACKED_STONE_BRICKS)
                || state.is(Blocks.MOSSY_STONE_BRICKS) || state.is(Blocks.MOSSY_COBBLESTONE);
    }

    private static boolean steep(ChunkAccess chunk, int x, int z, int y) {
        // Keep the check chunk-local so it never sees a neighbor's decoration state.
        var map = Heightmap.Types.WORLD_SURFACE_WG;
        return x > 0 && Math.abs(chunk.getHeight(map, x - 1, z) - y) > 2
                || x < 15 && Math.abs(chunk.getHeight(map, x + 1, z) - y) > 2
                || z > 0 && Math.abs(chunk.getHeight(map, x, z - 1) - y) > 2
                || z < 15 && Math.abs(chunk.getHeight(map, x, z + 1) - y) > 2;
    }

    private Optional<Route> plan(ChunkPos region) {
        int minX = region.x * REGION_CHUNKS, minZ = region.z * REGION_CHUNKS;
        int maxX = minX + REGION_CHUNKS - 1, maxZ = minZ + REGION_CHUNKS - 1;
        var candidates = new ArrayList<Candidate>();
        long seed = state.getLevelSeed();
        for (var set : sets) {
            var spread = (RandomSpreadStructurePlacement) set.placement();
            int spacing = spread.spacing();
            for (int x = Math.floorDiv(minX, spacing) * spacing; x <= maxX; x += spacing) {
                for (int z = Math.floorDiv(minZ, spacing) * spacing; z <= maxZ; z += spacing) {
                    var pos = spread.getPotentialStructureChunk(seed, x, z);
                    if (pos.x < minX + 3 || pos.x > maxX - 3 || pos.z < minZ + 3 || pos.z > maxZ - 3) continue;
                    int blockX = pos.getMiddleBlockX(), blockZ = pos.getMiddleBlockZ();
                    if (model.sample(blockX, blockZ).mainlandDistance() < EDGE_MARGIN) continue;
                    if (spread.isStructureChunk(state, pos.x, pos.z)) candidates.add(new Candidate(set, pos));
                }
            }
        }
        // Distribute the bounded previews across the region without biasing toward a compass direction.
        var random = new java.util.Random(seed ^ region.toLong() ^ SALT);
        Collections.shuffle(candidates, random);
        var anchors = new ArrayList<Anchor>();
        int previews = 0;
        for (var candidate : candidates) {
            // Optional routes can omit a landmark on a biome boundary. The final preview still uses
            // the complete selection list, including untagged entries that can win the placement.
            var pos = candidate.pos();
            var biome = surface.surfaceBiome(pos.getMiddleBlockX() >> 2, pos.getMiddleBlockZ() >> 2);
            if (candidate.set().structures().stream().noneMatch(entry -> entry.structure().is(LANDMARKS)
                    && entry.structure().value().biomes().contains(biome))) continue;
            if (previews++ >= MAX_CANDIDATES) break;
            var anchor = preview(candidate);
            if (anchor == null) continue;
            for (var other : anchors) {
                var route = connect(other, anchor);
                if (route != null) return Optional.of(route);
            }
            anchors.add(anchor);
        }
        return Optional.empty();
    }

    @Nullable
    private Anchor preview(Candidate candidate) {
        var pos = candidate.pos();
        var entries = new ArrayList<>(candidate.set().structures());
        var random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureSeed(state.getLevelSeed(), pos.x, pos.z);
        int total = entries.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
        // Match ChunkGenerator's weighted draws without replacement, including its failed-start fallback.
        while (!entries.isEmpty()) {
            int draw = random.nextInt(total);
            int index = 0;
            while ((draw -= entries.get(index).weight()) >= 0) index++;
            var entry = entries.remove(index);
            total -= entry.weight();
            var structure = entry.structure().value();
            var start = structure.generate(registries, generator, generator.getBiomeSource(), state.randomState(),
                    templates, state.getLevelSeed(), pos, 0, heights, structure.biomes()::contains);
            if (!start.isValid()) continue;
            if (!entry.structure().is(LANDMARKS)) return null;
            var pieces = start.getPieces();
            var bounds = pieces.getFirst().getBoundingBox();
            var approach = pieces.stream().filter(piece -> StructurePieceRoles.piece(piece, false) == StructurePieceRoles.Role.APPROACH)
                    .findFirst().map(piece -> piece.getBoundingBox().getCenter()).orElseGet(bounds::getCenter);
            return new Anchor(pos, entry.structure(), bounds, approach);
        }
        return null;
    }

    @Nullable
    private Route connect(Anchor first, Anchor second) {
        var from = first.approach();
        var to = second.approach();
        double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        double distance = Math.hypot(dx, dz);
        if (distance < MIN_LENGTH || distance > MAX_LENGTH) return null;
        long seed = state.getLevelSeed() ^ first.chunk().toLong() ^ Long.rotateLeft(second.chunk().toLong(), 29) ^ SALT;
        var random = RandomSource.create(seed);
        int bend = (18 + random.nextInt(31)) * (random.nextBoolean() ? 1 : -1);
        int regionSize = REGION_CHUNKS * 16;
        int minX = Math.floorDiv(first.chunk().x, REGION_CHUNKS) * regionSize;
        int minZ = Math.floorDiv(first.chunk().z, REGION_CHUNKS) * regionSize;
        var middle = new BlockPos(Mth.clamp((int) Math.round(from.getX() + dx / 2 - dz / distance * bend),
                minX + 2, minX + regionSize - 3), 0, Mth.clamp((int) Math.round(from.getZ() + dz / 2 + dx / distance * bend),
                minZ + 2, minZ + regionSize - 3));
        if (!dryLink(from, middle) || !dryLink(middle, to)) return null;

        var course = new ArrayList<BlockPos>();
        trace(course, from, middle);
        trace(course, middle, to);
        var paving = new HashMap<Long, LinkedHashSet<BlockPos>>();
        var markers = new HashMap<Long, List<Marker>>();
        int stretch = 35 + random.nextInt(19);
        int nextCairn = 24;
        int nextWall = 68;
        boolean visible = true;
        for (int i = 0; i < course.size(); i++) {
            if (i == stretch) {
                visible = !visible;
                stretch += visible ? 24 + random.nextInt(28) : 36 + random.nextInt(50);
            }
            if (!visible && i < course.size() - 38) continue;
            var p = course.get(i);
            var sample = model.sample(p.getX(), p.getZ());
            if (sample.riverDistance() < ContinentalModel.RIVER_CHANNEL_RADIUS + 6 || sample.mountains() > 0.58) continue;
            var next = course.get(Math.min(i + 1, course.size() - 1));
            boolean alongX = p.getX() != next.getX();
            paveColumn(paving, first, second, p);
            if (random.nextInt(5) != 0) paveColumn(paving, first, second, p.offset(alongX ? 0 : -1, 0, alongX ? -1 : 0));
            if (random.nextInt(5) != 0) paveColumn(paving, first, second, p.offset(alongX ? 0 : 1, 0, alongX ? 1 : 0));
            // Use a separate coordinate hash so adding markers preserves the original paving.
            if (i < 20 || i > course.size() - 20 || footprint(first.bounds(), p) || footprint(second.bounds(), p)) continue;
            var side = alongX ? Direction.NORTH : Direction.WEST;
            if (((Mth.getSeed(p) ^ seed) & 1) == 0) side = side.getOpposite();
            if (i >= nextCairn && visible && stretch - i <= 10 && addMarker(markers, p, side, true)) {
                nextCairn = i + 100;
            } else if (i >= nextWall && addMarker(markers, p, side, false)) {
                nextWall = i + 80;
            }
        }
        if (paving.size() < 4) return null;
        var chunks = new HashMap<Long, List<BlockPos>>();
        paving.forEach((chunk, columns) -> chunks.put(chunk, List.copyOf(columns)));
        markers.replaceAll((chunk, details) -> List.copyOf(details));
        return new Route(first, second, seed, Map.copyOf(chunks), Map.copyOf(markers));
    }

    private static boolean addMarker(Map<Long, List<Marker>> markers, BlockPos trail, Direction side, boolean cairn) {
        var chunk = new ChunkPos(trail);
        var base = trail.relative(side, 2);
        var along = side.getClockWise();
        if (!new ChunkPos(base.relative(along)).equals(chunk)
                || !new ChunkPos(base.relative(along.getOpposite())).equals(chunk)) return false;
        markers.computeIfAbsent(chunk.toLong(), ignored -> new ArrayList<>()).add(new Marker(trail, side, cairn));
        return true;
    }

    private boolean dryLink(BlockPos from, BlockPos to) {
        var owner = model.sample(from.getX(), from.getZ()).continent();
        for (int i = 0; i <= 16; i++) {
            var p = point(from, to, i, 16);
            var sample = model.sample(p.getX(), p.getZ());
            if (sample.mainlandDistance() < 24 || !sample.continent().equals(owner)) return false;
        }
        return true;
    }

    private static void trace(List<BlockPos> course, BlockPos from, BlockPos to) {
        int steps = Math.max(Math.abs(from.getX() - to.getX()), Math.abs(from.getZ() - to.getZ()));
        if (course.isEmpty()) course.add(from.atY(0));
        for (int i = 1; i <= steps; i++) course.add(point(from, to, i, steps));
    }

    private static BlockPos point(BlockPos from, BlockPos to, int step, int steps) {
        double t = (double) step / steps;
        return new BlockPos((int) Math.round(from.getX() + t * (to.getX() - from.getX())), 0,
                (int) Math.round(from.getZ() + t * (to.getZ() - from.getZ())));
    }

    private static void paveColumn(Map<Long, LinkedHashSet<BlockPos>> paving, Anchor first, Anchor second, BlockPos pos) {
        if (footprint(first.bounds(), pos) || footprint(second.bounds(), pos)) return;
        paving.computeIfAbsent(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4), ignored -> new LinkedHashSet<>()).add(pos);
    }

    private static boolean footprint(BoundingBox box, BlockPos pos) {
        return pos.getX() >= box.minX() && pos.getX() <= box.maxX() && pos.getZ() >= box.minZ() && pos.getZ() <= box.maxZ();
    }

    private record Candidate(StructureSet set, ChunkPos pos) {}
    public record Anchor(ChunkPos chunk, Holder<Structure> structure, BoundingBox bounds, BlockPos approach) {}
    public record Marker(BlockPos trail, Direction side, boolean cairn) {}
    public record Route(Anchor first, Anchor second, long seed, Map<Long, List<BlockPos>> paving,
                        Map<Long, List<Marker>> markers) {}
}
