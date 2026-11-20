package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.continent.ContinentalModel;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanLinkedOpenHashMap;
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

import java.util.HashMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Bounded spatial filtering of the surface palette. Interior and boundary decisions use the same unfiltered field. */
final class SurfaceBiomeRegions {
    private static final int CACHE_SIZE = 8192;
    private static final float SHELF_EDGE = -0.455F;
    private static final float OPEN_OCEAN = -0.80F;
    private static final float ISLAND_PROVINCE = -1.05F;
    private static final TagKey<Biome> PRESERVE_SHAPE = TagKey.create(Registries.BIOME, MinecraftRedux.id("preserve_surface_biome_shape"));
    private static final int[][] RING = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    private static final Set<String> PROTECTED_REDUX = Set.of("mirage_isles", "warped_mesa", "desert_cliff", "glacier_valley",
            "frozen_shore", "mud_beach", "tropical_beach",
            "frozen_cliffs", "basalt_cliffs", "marble_cliffs",
            "valley_clearing", "birch_taiga", "lichen_woodlands", "bamboo_wetlands",
            "emerald_peaks", "yellowstone", "desert_oasis");
    private static final Set<String> CUSTOM_DRY = Set.of("ancient_sands", "scorched_dunes", "desert_spires",
            "desert_oasis", "sandstone_valley", "canyon", "sulfur_crags", "coniferous_badlands");
    private static final Set<ResourceKey<Biome>> DRY = Set.of(Biomes.DESERT, Biomes.BADLANDS,
            Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS);
    private static final Set<ResourceKey<Biome>> SNOW = Set.of(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES);
    private static final Set<ResourceKey<Biome>> GREEN = Set.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS,
            Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.FLOWER_FOREST,
            Biomes.DARK_FOREST, Biomes.MEADOW, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
    private static final Set<String> CUSTOM_GREEN = Set.of("grapevine_fields", "cypress_fields",
            "temperate_highlands", "forested_highlands", "valley_clearing", "tropical_basin", "lavender_valley",
            "pale_garden", "dappled_forest", "sparse_forest");

    private enum Kind { PROTECTED, OCEAN, RIVER, DRY, SNOW, GREEN, OTHER }
    private record Sample(Holder<Biome> biome, Kind kind, Niche niche, boolean inland) {}
    private final Climate.Sampler sampler;
    private final ContinentalModel geography;
    private final Climate.RTree<Sample> index;
    private final Climate.RTree<Sample> oceans;
    private final Climate.RTree<Sample> rivers;
    private final boolean limitOldBasin;
    private final int radius;
    private final int coreRadius;
    private final int coreDiagonal;
    private final int coreGrid;
    private final Holder<Biome> brushland;
    private final Holder<Biome> woodland;
    private final Set<Holder<Biome>> surfaceBiomes;
    private final ThreadLocal<Cache> caches = ThreadLocal.withInitial(Cache::new);

    SurfaceBiomeRegions(Climate.Sampler sampler, ContinentalModel geography,
            List<Pair<Climate.ParameterPoint, Holder<Biome>>> palette, int blocks) {
        this.sampler = sampler;
        this.geography = geography;
        radius = blocks == 0 ? 0 : Math.max(1, Math.round(blocks / 4F));
        coreRadius = Math.max(1, radius / 2);
        coreDiagonal = Math.max(1, (int) Math.round(coreRadius / Math.sqrt(2)));
        coreGrid = Math.max(1, radius / 3);
        Map<Holder<Biome>, Sample> entries = new HashMap<>();
        var cells = palette.stream().map(entry -> Pair.of(entry.getFirst(),
                entries.computeIfAbsent(entry.getSecond(), biome -> new Sample(biome, kind(biome), Niche.of(biome), true)))).toList();
        var riverCells = cells.stream().filter(cell -> cell.getSecond().kind() == Kind.RIVER).toList();
        var otherCells = cells.stream().filter(cell -> cell.getSecond().kind() != Kind.RIVER).toList();
        rivers = riverCells.isEmpty() || otherCells.isEmpty() ? null : Climate.RTree.create(riverCells);
        index = Climate.RTree.create(rivers == null ? cells : otherCells);
        var oceanCells = cells.stream().filter(cell -> cell.getSecond().kind() == Kind.OCEAN).toList();
        oceans = oceanCells.isEmpty() ? null : Climate.RTree.create(oceanCells);
        limitOldBasin = radius > 0 && cells.stream().anyMatch(cell -> cell.getSecond().niche() == Niche.TROPICAL_BASIN
                && cell.getFirst().temperature().min() < 0);
        surfaceBiomes = Set.copyOf(entries.keySet());
        brushland = entries.keySet().stream().filter(biome -> biome.is(MinecraftRedux.id("brushland"))).findFirst().orElse(null);
        woodland = entries.keySet().stream().filter(biome -> biome.is(Biomes.GROVE)).findFirst().orElse(null);
    }

    boolean isSurface(Holder<Biome> biome) { return surfaceBiomes.contains(biome); }

    Holder<Biome> biome(int x, int z) {
        var cache = caches.get();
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

        int reach = radius + coreRadius;
        int limit = reach * reach + 1;
        int nearest = limit, dry = limit, green = limit, snow = limit;
        var winner = center;
        for (int cx = Math.floorDiv(x - reach, coreGrid) * coreGrid; cx <= x + reach; cx += coreGrid) {
            for (int cz = Math.floorDiv(z - reach, coreGrid) * coreGrid; cz <= z + reach; cz += coreGrid) {
                int dx = cx - x, dz = cz - z;
                int distance = dx * dx + dz * dz;
                if (distance >= limit) continue;
                var candidate = sample(cx, cz, cache);
                if (!candidate.inland() || !latticeCore(cx, cz, candidate, cache)) continue;
                if (distance < nearest) {
                    nearest = distance;
                    winner = candidate;
                }
                switch (candidate.kind()) {
                    case DRY -> dry = Math.min(dry, distance);
                    case GREEN -> green = Math.min(green, distance);
                    case SNOW -> snow = Math.min(snow, distance);
                    default -> {}
                }
            }
        }
        // Extend the closest substantial region into ground with no interior of its own.
        if (winner.kind() == Kind.DRY || winner.kind() == Kind.GREEN) {
            if (brushland != null && facingBoundary(dry, green, limit)) return new Region(brushland, true);
        }
        if (winner.kind() == Kind.SNOW || winner.kind() == Kind.GREEN) {
            if (woodland != null && facingBoundary(snow, green, limit)) return new Region(woodland, true);
        }
        return new Region(winner.biome(), true);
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

    private boolean facingBoundary(int first, int second, int limit) {
        return first < limit && second < limit && Math.abs(Math.sqrt(first) - Math.sqrt(second)) <= radius;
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
            var river = nearest(rivers, coordinates).value;
            var result = new Sample(river.biome(), river.kind(), river.niche(), false);
            remember(cache.raw, key, result);
            return result;
        }
        var original = nearest(index, coordinates);
        var entry = original.value;
        if (entry.niche() != Niche.ANY && entry.niche().rejects(point, limitOldBasin)) {
            var rejected = EnumSet.noneOf(Niche.class);
            for (var niche : Niche.values()) if (niche.rejects(point, limitOldBasin)) rejected.add(niche);
            // Begin with the rejected original at maximum distance. It keeps the search
            // nonnull through fully rejected subtrees and serves as the fallback.
            entry = index.root.search(coordinates, original, (node, target) ->
                    node instanceof Climate.RTree.Leaf<Sample> leaf && rejected.contains(leaf.value.niche())
                            ? Long.MAX_VALUE : node.distance(target)).value;
        }
        if (entry.kind() == Kind.OCEAN) entry = offshoreBiome(x, z, point, entry);
        var result = entry.kind() != Kind.PROTECTED && entry.kind() != Kind.OCEAN && entry.kind() != Kind.RIVER
                && point.continentalness() > Climate.quantizeCoord(-0.06F)
                ? entry : new Sample(entry.biome(), entry.kind(), entry.niche(), false);
        remember(cache.raw, key, result);
        return result;
    }

    private Sample offshoreBiome(int quartX, int quartZ, Climate.TargetPoint point, Sample coastal) {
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
        return nearest(oceans, marinePoint.toParameterArray()).value;
    }

    private static Climate.RTree.Leaf<Sample> nearest(Climate.RTree<Sample> index, long[] coordinates) {
        // Vanilla's last-hit shortcut can settle exact ties differently by thread and traversal order.
        return index.root.search(coordinates, null, Climate.RTree.Node::distance);
    }

    private enum Niche {
        ANY, TROPICAL_BASIN, GLACIAL_CHASM, SANDSTONE_VALLEY, DESERT_OASIS;

        static Niche of(Holder<Biome> biome) {
            if (biome.is(MinecraftRedux.id("tropical_basin"))) return TROPICAL_BASIN;
            if (biome.is(MinecraftRedux.id("glacial_chasm"))) return GLACIAL_CHASM;
            if (biome.is(MinecraftRedux.id("sandstone_valley"))) return SANDSTONE_VALLEY;
            if (biome.is(MinecraftRedux.id("desert_oasis"))) return DESERT_OASIS;
            return ANY;
        }

        boolean rejects(Climate.TargetPoint point, boolean limitOldBasin) {
            float t = Climate.unquantizeCoord(point.temperature()), h = Climate.unquantizeCoord(point.humidity());
            float c = Climate.unquantizeCoord(point.continentalness()), e = Climate.unquantizeCoord(point.erosion());
            return switch (this) {
                case ANY -> false;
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
        if (biome.is(PRESERVE_SHAPE) || biome.is(BiomeTags.IS_BEACH)) return Kind.PROTECTED;
        if (biome.is(BiomeTags.IS_OCEAN)) return Kind.OCEAN;
        var key = biome.unwrapKey().orElse(null);
        if (key == null) return Kind.OTHER;
        var id = key.location();
        var path = id.getPath();
        if ((id.getNamespace().equals("minecraft") || id.getNamespace().equals(MinecraftRedux.MOD_ID))
                && path.endsWith("river")) return Kind.RIVER;
        if (id.getNamespace().equals(MinecraftRedux.MOD_ID)) {
            if (path.equals("mantled_forest") || path.equals("snowy_old_growth_taiga")) return Kind.SNOW;
            if (path.equals("kelp_forest") || path.equals("stone_ocean")) return Kind.OCEAN;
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
    }
}
