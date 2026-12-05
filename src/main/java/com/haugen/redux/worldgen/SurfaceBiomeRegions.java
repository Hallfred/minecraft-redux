package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.worldgen.continent.ContinentalModel;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntBinaryOperator;

/** Bounded spatial filtering of the surface palette. Interior and boundary decisions use the same unfiltered field. */
final class SurfaceBiomeRegions {
    private static final int CACHE_SIZE = 8192;
    private static final float SHELF_EDGE = -0.455F;
    private static final float OPEN_OCEAN = -0.80F;
    private static final float ISLAND_PROVINCE = -1.05F;
    private static final TagKey<Biome> PRESERVE_SHAPE = TagKey.create(Registries.BIOME, MinecraftRedux.id("preserve_surface_biome_shape"));
    private static final int[][] RING = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    private static final int[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final Set<String> PROTECTED_REDUX = Set.of("mirage_isles", "glacier_valley",
            "frozen_shore", "mud_beach", "tropical_beach",
            "frozen_cliffs", "basalt_cliffs", "marble_cliffs",
            "valley_clearing", "birch_taiga", "lichen_woodlands", "taiga_basin", "desert_oasis");
    private static final Set<String> CUSTOM_DRY = Set.of("ancient_sands",
            "desert_oasis", "sandstone_valley", "canyon", "sulfur_crags", "coniferous_badlands");
    private static final Set<ResourceKey<Biome>> DRY = Set.of(Biomes.DESERT, Biomes.BADLANDS,
            Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS);
    private static final Set<ResourceKey<Biome>> SNOW = Set.of(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES);
    private static final Set<ResourceKey<Biome>> GREEN = Set.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS,
            Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.FLOWER_FOREST,
            Biomes.DARK_FOREST, Biomes.MEADOW, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
    private static final Set<String> CUSTOM_GREEN = Set.of(
            "temperate_highlands", "forested_highlands", "valley_clearing", "tropical_basin",
            "pale_garden", "dappled_forest", "sparse_forest");

    private enum Kind { PROTECTED, OCEAN, RIVER, DRY, SNOW, GREEN, OTHER }
    private record Sample(Holder<Biome> biome, Kind kind, Niche niche, boolean inland) {}
    private final Climate.Sampler sampler;
    private final ContinentalModel geography;
    private final IntBinaryOperator noiseHeight;
    private final int wetlandCeiling;
    private final Climate.RTree<Sample> index;
    private final StableClimateSearch<Sample> landSearch;
    private final StableClimateSearch<Sample> oceans;
    private final StableClimateSearch<Sample> rivers;
    private final boolean limitOldBasin;
    private final int radius;
    private final int coreRadius;
    private final int coreDiagonal;
    private final int coreGrid;
    private final int minimumArea;
    private final List<List<GridPoint>> coreSearch;
    private final Holder<Biome> brushland;
    private final Holder<Biome> woodland;
    private final Map<Holder<Biome>, Integer> paletteOrder;
    private final ThreadLocal<Cache> caches = ThreadLocal.withInitial(Cache::new);

    SurfaceBiomeRegions(Climate.Sampler sampler, ContinentalModel geography,
            List<Pair<Climate.ParameterPoint, Holder<Biome>>> palette, int blocks,
            IntBinaryOperator noiseHeight, int seaLevel) {
        this.sampler = sampler;
        this.geography = geography;
        this.noiseHeight = noiseHeight;
        wetlandCeiling = seaLevel + 16;
        radius = blocks == 0 ? 0 : Math.max(1, Math.round(blocks / 4F));
        coreRadius = Math.max(1, radius / 2);
        coreDiagonal = Math.max(1, (int) Math.round(coreRadius / Math.sqrt(2)));
        coreGrid = Math.max(1, radius / 3);
        minimumArea = Math.max(2, coreRadius * coreRadius);
        coreSearch = coreSearch();
        Map<Holder<Biome>, Sample> entries = new HashMap<>();
        var cells = palette.stream().map(entry -> Pair.of(entry.getFirst(),
                entries.computeIfAbsent(entry.getSecond(), biome -> new Sample(biome, kind(biome), Niche.of(biome), true)))).toList();
        var riverCells = cells.stream().filter(cell -> cell.getSecond().kind() == Kind.RIVER).toList();
        var otherCells = cells.stream().filter(cell -> cell.getSecond().kind() != Kind.RIVER).toList();
        rivers = riverCells.isEmpty() || otherCells.isEmpty() ? null : new StableClimateSearch<>(Climate.RTree.create(riverCells));
        index = Climate.RTree.create(rivers == null ? cells : otherCells);
        landSearch = new StableClimateSearch<>(index);
        var oceanCells = cells.stream().filter(cell -> cell.getSecond().kind() == Kind.OCEAN).toList();
        oceans = oceanCells.isEmpty() ? null : new StableClimateSearch<>(Climate.RTree.create(oceanCells));
        limitOldBasin = radius > 0 && cells.stream().anyMatch(cell -> cell.getSecond().niche() == Niche.TROPICAL_BASIN
                && cell.getFirst().temperature().min() < 0);
        Map<Holder<Biome>, Integer> order = new HashMap<>();
        for (var cell : cells) order.putIfAbsent(cell.getSecond().biome(), order.size());
        paletteOrder = Map.copyOf(order);
        brushland = entries.keySet().stream().filter(biome -> biome.is(MinecraftRedux.id("brushland"))).findFirst().orElse(null);
        woodland = entries.keySet().stream().filter(biome -> biome.is(Biomes.GROVE)).findFirst().orElse(null);
    }

    boolean isSurface(Holder<Biome> biome) { return paletteOrder.containsKey(biome); }

    Holder<Biome> biome(int x, int z) {
        var cache = caches.get();
        long key = ChunkPos.asLong(x, z);
        var cached = cache.resolved.getAndMoveToFirst(key);
        if (cached != null) return cached;
        var center = shape(x, z, cache);
        if (radius == 0 || !sample(x, z, cache).inland() || substantial(x, z, center, cache)) {
            remember(cache.resolved, key, center);
            return center;
        }

        // Reassign the whole pocket to a touching, established region. This joins the replacement
        // to that region and prevents simultaneous queries from swapping two little pockets.
        long[] pocket = cache.component.toLongArray();
        Map<Holder<Biome>, Integer> border = new HashMap<>();
        for (long cell : pocket) for (var side : SIDES) {
            int nx = ChunkPos.getX(cell) + side[0], nz = ChunkPos.getZ(cell) + side[1];
            var neighbor = shape(nx, nz, cache);
            if (!center.equals(neighbor) && sample(nx, nz, cache).inland() && substantial(nx, nz, neighbor, cache))
                border.merge(neighbor, 1, Integer::sum);
        }
        var winner = center;
        int contacts = 0;
        for (var entry : border.entrySet()) {
            int count = entry.getValue();
            var biome = entry.getKey();
            if (count > contacts || (count == contacts && paletteOrder.get(biome) < paletteOrder.get(winner))) {
                winner = biome;
                contacts = count;
            }
        }
        for (long cell : pocket) remember(cache.resolved, cell, winner);
        return winner;
    }

    private boolean substantial(int x, int z, Holder<Biome> biome, Cache cache) {
        long first = ChunkPos.asLong(x, z);
        if (cache.substantial.getAndMoveToFirst(first)) return true;
        var component = cache.component;
        var visited = cache.visited;
        component.clear();
        visited.clear();
        component.add(first);
        visited.add(first);
        for (int i = 0; i < component.size(); i++) {
            long cell = component.getLong(i);
            int cx = ChunkPos.getX(cell), cz = ChunkPos.getZ(cell);
            if (component.size() >= minimumArea || cache.substantial.getAndMoveToFirst(cell) || !sample(cx, cz, cache).inland()) {
                for (int j = 0; j < component.size(); j++) {
                    cache.substantial.putAndMoveToFirst(component.getLong(j), true);
                    if (cache.substantial.size() > CACHE_SIZE) cache.substantial.removeLastBoolean();
                }
                return true;
            }
            for (var side : SIDES) {
                int nx = cx + side[0], nz = cz + side[1];
                long neighbor = ChunkPos.asLong(nx, nz);
                if (visited.add(neighbor) && biome.equals(shape(nx, nz, cache))) component.add(neighbor);
            }
        }
        return false;
    }

    private Holder<Biome> shape(int x, int z, Cache cache) {
        var center = region(x, z, cache);
        if (radius == 0 || !center.edge()) return center.biome();
        long key = ChunkPos.asLong(x, z);
        var cleaned = cache.cleaned.getAndMoveToFirst(key);
        if (cleaned == null) {
            cleaned = closeGap(x, z, center.biome(), cache);
            remember(cache.cleaned, key, cleaned);
        }
        return cleaned;
    }

    private record Region(Holder<Biome> biome, boolean edge) {}

    private Region region(int x, int z, Cache cache) {
        long key = ChunkPos.asLong(x, z);
        var result = cache.filtered.getAndMoveToFirst(key);
        if (result == null) {
            result = merge(x, z, cache);
            remember(cache.filtered, key, result);
        }
        return result;
    }

    private Region merge(int x, int z, Cache cache) {
        var center = sample(x, z, cache);
        if (radius == 0 || !center.inland()) return new Region(center.biome(), false);

        // The center already has enough width to be part of a region. This also keeps
        // interior queries cheap. Border queries below use a shared lattice of cores.
        if (hasCore(x, z, center, cache)) return new Region(center.biome(), false);

        Sample winner = null;
        double nearest = 0;
        boolean grove = false;
        int phase = Math.floorMod(x, coreGrid) * coreGrid + Math.floorMod(z, coreGrid);
        for (var offset : coreSearch.get(phase)) {
            if (winner != null && offset.distance() - nearest > radius) break;
            int cx = x + offset.x(), cz = z + offset.z();
            var candidate = sample(cx, cz, cache);
            if (!candidate.inland() || !latticeCore(cx, cz, candidate, cache)) continue;
            if (winner == null) {
                winner = candidate;
                nearest = offset.distance();
                // Only these kinds can supply transition bands. All others just need the nearest core.
                if (winner.kind() != Kind.DRY && winner.kind() != Kind.GREEN && winner.kind() != Kind.SNOW) break;
                continue;
            }
            if (brushland != null && facing(winner, candidate, Kind.DRY)) return new Region(brushland, true);
            if (woodland != null && facing(winner, candidate, Kind.SNOW)) {
                if (winner.kind() == Kind.SNOW || brushland == null) return new Region(woodland, true);
                grove = true;
            }
        }
        return new Region(grove ? woodland : (winner == null ? center : winner).biome(), true);
    }

    private record GridPoint(int x, int z, double distance) {}

    private List<List<GridPoint>> coreSearch() {
        int reach = radius + coreRadius;
        var phases = new ArrayList<List<GridPoint>>();
        for (int xPhase = 0; xPhase < coreGrid; xPhase++) for (int zPhase = 0; zPhase < coreGrid; zPhase++) {
            var points = new ArrayList<GridPoint>();
            for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
                if (Math.floorMod(x + xPhase, coreGrid) != 0 || Math.floorMod(z + zPhase, coreGrid) != 0) continue;
                int distance = x * x + z * z;
                if (distance <= reach * reach) points.add(new GridPoint(x, z, Math.sqrt(distance)));
            }
            // Stable sorting keeps the X/Z tie break of the original lattice walk.
            points.sort(Comparator.comparingDouble(GridPoint::distance));
            phases.add(points);
        }
        return phases;
    }

    private Holder<Biome> closeGap(int x, int z, Holder<Biome> center, Cache cache) {
        int step = Math.max(1, Math.round(radius * 0.4F));
        // Finish on the merged field so a tight bend between three regions cannot leave
        // a one-column trace. Real boundaries still have different biomes on either side.
        var west = region(x - step, z, cache).biome();
        if (!center.equals(west) && west.equals(region(x + step, z, cache).biome())
                && sample(x - step, z, cache).inland() && sample(x + step, z, cache).inland()) return west;
        var north = region(x, z - step, cache).biome();
        if (!center.equals(north) && north.equals(region(x, z + step, cache).biome())
                && sample(x, z - step, cache).inland() && sample(x, z + step, cache).inland()) return north;
        return center;
    }

    private static boolean facing(Sample first, Sample second, Kind type) {
        return (first.kind() == type && second.kind() == Kind.GREEN)
                || (first.kind() == Kind.GREEN && second.kind() == type);
    }

    private boolean latticeCore(int x, int z, Sample center, Cache cache) {
        long key = ChunkPos.asLong(x, z);
        if (cache.cores.containsKey(key)) return cache.cores.getAndMoveToFirst(key);
        boolean result = hasCore(x, z, center, cache);
        cache.cores.putAndMoveToFirst(key, result);
        if (cache.cores.size() > CACHE_SIZE) cache.cores.removeLastBoolean();
        return result;
    }

    private boolean hasCore(int x, int z, Sample center, Cache cache) {
        for (var direction : RING) {
            int distance = direction[0] == 0 || direction[1] == 0 ? coreRadius : coreDiagonal;
            var neighbor = sample(x + direction[0] * distance, z + direction[1] * distance, cache);
            if (!neighbor.inland() || !center.biome().equals(neighbor.biome())) return false;
        }
        return true;
    }

    private Sample sample(int x, int z, Cache cache) {
        long key = ChunkPos.asLong(x, z);
        var cached = cache.raw.getAndMoveToFirst(key);
        if (cached != null) return cached;
        var point = SurfaceClimate.sampleAtDepth(sampler, x, 0, z, 0);
        long[] coordinates = point.toParameterArray();
        if (rivers != null && point.continentalness() >= Climate.quantizeCoord(-0.16F)
                && geography.sample(QuartPos.toBlock(x), QuartPos.toBlock(z)).riverDistance() < ContinentalModel.RIVER_CHANNEL_RADIUS) {
            var river = cache.rivers.nearest(rivers, coordinates).value;
            var result = new Sample(river.biome(), river.kind(), river.niche(), false);
            remember(cache.raw, key, result);
            return result;
        }
        var original = cache.land.nearest(landSearch, coordinates);
        var entry = original.value;
        if (rejects(entry.niche(), point, x, z)) {
            var rejected = EnumSet.noneOf(Niche.class);
            for (var niche : Niche.values()) if (rejects(niche, point, x, z)) rejected.add(niche);
            // Begin with the rejected original at maximum distance. It keeps the search
            // nonnull through fully rejected subtrees and serves as the fallback.
            entry = index.root.search(coordinates, original, (node, target) ->
                    node instanceof Climate.RTree.Leaf<Sample> leaf && rejected.contains(leaf.value.niche())
                            ? Long.MAX_VALUE : node.distance(target)).value;
        }
        if (entry.kind() == Kind.OCEAN) entry = offshoreBiome(x, z, point, entry, cache);
        var result = entry.kind() != Kind.PROTECTED && entry.kind() != Kind.OCEAN && entry.kind() != Kind.RIVER
                && point.continentalness() > Climate.quantizeCoord(-0.06F)
                ? entry : new Sample(entry.biome(), entry.kind(), entry.niche(), false);
        remember(cache.raw, key, result);
        return result;
    }

    private boolean rejects(Niche niche, Climate.TargetPoint point, int x, int z) {
        if (niche.wetland()) {
            float temperature = Climate.unquantizeCoord(point.temperature());
            float minimum = niche == Niche.WARM_WETLAND ? 0.32F : 0.16F;
            return temperature < minimum || noiseHeight.applyAsInt(x, z) > wetlandCeiling;
        }
        return niche.rejects(point, limitOldBasin);
    }

    private Sample offshoreBiome(int quartX, int quartZ, Climate.TargetPoint point, Sample coastal, Cache cache) {
        float continentalness = Climate.unquantizeCoord(point.continentalness());
        if (continentalness >= SHELF_EDGE || continentalness <= ISLAND_PROVINCE) return coastal;
        // Continental latitude still colors the shelf. Offshore waters use broad, seeded
        // temperature regions that cross the boundaries between neighboring continents.
        double blend = (1 - LandscapeNoise.smooth(OPEN_OCEAN, SHELF_EDGE, continentalness))
                * LandscapeNoise.smooth(ISLAND_PROVINCE, -0.95, continentalness);
        int x = QuartPos.toBlock(quartX), z = QuartPos.toBlock(quartZ);
        double offshore = geography.noise(x, z, 5200, 61) * 0.75 + geography.noise(x, z, 2500, 62) * 0.12;
        double temperature = LandscapeNoise.mix(Climate.unquantizeCoord(point.temperature()), offshore, blend);
        var marinePoint = new Climate.TargetPoint(Climate.quantizeCoord((float) temperature), point.humidity(),
                point.continentalness(), point.erosion(), point.depth(), point.weirdness());
        return cache.oceans.nearest(oceans, marinePoint.toParameterArray()).value;
    }

    private enum Niche {
        ANY, TROPICAL_BASIN, GLACIAL_CHASM, SANDSTONE_VALLEY, DESERT_OASIS, WETLAND, WARM_WETLAND;

        static Niche of(Holder<Biome> biome) {
            if (biome.is(MinecraftRedux.id("tropical_basin"))) return TROPICAL_BASIN;
            if (biome.is(MinecraftRedux.id("glacial_chasm"))) return GLACIAL_CHASM;
            if (biome.is(MinecraftRedux.id("sandstone_valley"))) return SANDSTONE_VALLEY;
            if (biome.is(MinecraftRedux.id("desert_oasis"))) return DESERT_OASIS;
            if (biome.is(Biomes.MANGROVE_SWAMP) || biome.is(MinecraftRedux.id("bamboo_wetlands"))) return WARM_WETLAND;
            if (biome.is(Biomes.SWAMP) || biome.is(ReduxBiomes.MARSHLANDS)
                    || biome.is(MinecraftRedux.id("dark_swamp"))) return WETLAND;
            return ANY;
        }

        boolean wetland() { return this == WETLAND || this == WARM_WETLAND; }

        boolean rejects(Climate.TargetPoint point, boolean limitOldBasin) {
            float t = Climate.unquantizeCoord(point.temperature()), h = Climate.unquantizeCoord(point.humidity());
            float c = Climate.unquantizeCoord(point.continentalness()), e = Climate.unquantizeCoord(point.erosion());
            return switch (this) {
                case ANY, WETLAND, WARM_WETLAND -> false;
                case TROPICAL_BASIN -> limitOldBasin && (t < 0.2F || t > 0.55F || h < 0.3F || c < 0.03F || e < 0.05F || e > 0.4F);
                case GLACIAL_CHASM -> t > -0.55F || h < -0.3F || h > 0.5F || c < 0.06F || e < 0.4F || e > 0.82F;
                case SANDSTONE_VALLEY -> t < 0.55F || h > 0.05F || c < 0.06F || e < 0.4F || e > 0.78F;
                case DESERT_OASIS -> t < 0.55F || h < 0.35F || c < -0.09F || c > 0.28F || e < 0.05F || e > 0.78F;
            };
        }
    }

    private static <T> void remember(Long2ObjectLinkedOpenHashMap<T> map, long key, T value) {
        map.putAndMoveToFirst(key, value);
        if (map.size() > CACHE_SIZE) map.removeLast();
    }

    private static Kind kind(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_RIVER)) return Kind.RIVER;
        // Wetland borders follow eligible terrain columns, so smoothing cannot spread them uphill.
        if (Niche.of(biome).wetland() || biome.is(PRESERVE_SHAPE) || biome.is(BiomeTags.IS_BEACH)) return Kind.PROTECTED;
        if (biome.is(BiomeTags.IS_OCEAN)) return Kind.OCEAN;
        var key = biome.unwrapKey().orElse(null);
        if (key == null) return Kind.OTHER;
        var id = key.location();
        var path = id.getPath();
        if ((id.getNamespace().equals("minecraft") || id.getNamespace().equals(MinecraftRedux.MOD_ID))
                && path.endsWith("river")) return Kind.RIVER;
        if (id.getNamespace().equals(MinecraftRedux.MOD_ID)) {
            if (path.equals("mantled_forest") || path.equals("snowy_old_growth_taiga")) return Kind.SNOW;
            if (path.equals("kelp_forest") || path.equals("stone_ocean") || path.equals("ancient_dead_coral_reef")) return Kind.OCEAN;
            if (PROTECTED_REDUX.contains(path)) return Kind.PROTECTED;
            if (CUSTOM_DRY.contains(path)) return Kind.DRY;
            if (CUSTOM_GREEN.contains(path)) return Kind.GREEN;
        } else if (id.getNamespace().equals("minecraft")) {
            if (path.endsWith("ocean")) return Kind.OCEAN;
            if (path.endsWith("beach") || key.equals(Biomes.STONY_SHORE)
                    || key.equals(Biomes.MUSHROOM_FIELDS) || key.equals(Biomes.JUNGLE) || key.equals(Biomes.ICE_SPIKES))
                return Kind.PROTECTED;
            if (DRY.contains(key)) return Kind.DRY;
            if (SNOW.contains(key)) return Kind.SNOW;
            if (GREEN.contains(key)) return Kind.GREEN;
        }
        return Kind.OTHER;
    }

    private static final class Cache {
        final Long2ObjectLinkedOpenHashMap<Sample> raw = new Long2ObjectLinkedOpenHashMap<>();
        final Long2ObjectLinkedOpenHashMap<Region> filtered = new Long2ObjectLinkedOpenHashMap<>();
        final Long2ObjectLinkedOpenHashMap<Holder<Biome>> cleaned = new Long2ObjectLinkedOpenHashMap<>();
        final Long2BooleanLinkedOpenHashMap cores = new Long2BooleanLinkedOpenHashMap();
        final Long2BooleanLinkedOpenHashMap substantial = new Long2BooleanLinkedOpenHashMap();
        final Long2ObjectLinkedOpenHashMap<Holder<Biome>> resolved = new Long2ObjectLinkedOpenHashMap<>();
        final LongOpenHashSet visited = new LongOpenHashSet();
        final LongArrayList component = new LongArrayList();
        final StableClimateSearch.Cursor<Sample> land = new StableClimateSearch.Cursor<>();
        final StableClimateSearch.Cursor<Sample> oceans = new StableClimateSearch.Cursor<>();
        final StableClimateSearch.Cursor<Sample> rivers = new StableClimateSearch.Cursor<>();
    }
}
