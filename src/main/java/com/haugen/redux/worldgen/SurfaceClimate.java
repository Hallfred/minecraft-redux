package com.haugen.redux.worldgen;

import com.haugen.redux.worldgen.continent.ContinentalClimate;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/** Final-terrain biome depth without world/chunk reads, generation feedback, or an unbounded coordinate cache. */
public final class SurfaceClimate {
    private static final int CACHE_SIZE = 4096;
    private final MultiNoiseBiomeSource source;
    private final RandomState state;
    private final NoiseGeneratorSettings settings;
    private final ContinentalClimate.Seed seed;
    private final SurfaceBiomeRegions regions;
    private final boolean hasSurfacePalette;
    private final LevelHeightAccessor heightAccessor;
    private final LoadingCache<Long, int[]> noiseHeights;
    private final ThreadLocal<Cache> caches;
    private final BiomeManager surfaceManager;
    private final Map<Holder<Biome>, List<LandscapeFeature.Config>> terrainByBiome = new ConcurrentHashMap<>();

    public SurfaceClimate(MultiNoiseBiomeSource source, RandomState state, NoiseGeneratorSettings settings, ContinentalClimate.Seed seed) {
        this.source = source;
        this.state = state;
        this.settings = settings;
        this.seed = seed;
        var parameters = com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy.INSTANCE.replaceBiomes(
                ((com.haugen.redux.mixin.MultiNoiseBiomeSourceAccessor) source).redux$parameters());
        var surface = parameters.values().stream().filter(entry -> entry.getFirst().depth().min() <= 0).toList();
        hasSurfacePalette = !surface.isEmpty();
        // Explicit cave-only datapacks retain their chosen palette.
        regions = new SurfaceBiomeRegions(state.sampler(), seed.model, surface.isEmpty() ? parameters.values() : surface,
                hasSurfacePalette ? seed.model.settings().surfaceBiomeSmoothing() : 0);
        long worldSeed = seed.seed;
        caches = ThreadLocal.withInitial(() -> new Cache(worldSeed));
        surfaceManager = new BiomeManager((x, y, z) -> surfaceBiome(x, z), BiomeManager.obfuscateSeed(worldSeed));
        heightAccessor = LevelHeightAccessor.create(settings.noiseSettings().minY(), settings.noiseSettings().height());
        // Batch sixteen quart columns through one vanilla noise interpolator. Share immutable results across workers.
        noiseHeights = CacheBuilder.newBuilder().maximumSize(512).build(new CacheLoader<>() {
            @Override public int[] load(Long chunk) { return noiseHeights(ChunkPos.getX(chunk) * 16, ChunkPos.getZ(chunk) * 16); }
        });
    }

    public Holder<Biome> biome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        double depth = depth(quartX, quartY, quartZ);
        // Nearest-box selection alone can choose a cave even at depth zero. Require shallow cover;
        // the deliberate exposure lift above permits cave selection only inside a seeded discovery.
        if (hasSurfacePalette && depth <= 12.0 / 128.0) return surfaceBiome(quartX, quartZ);
        var biome = source.getNoiseBiome(sampleAtDepth(sampler, quartX, quartY, quartZ, (float) depth));
        return hasSurfacePalette && regions.isSurface(biome) ? surfaceBiome(quartX, quartZ) : biome;
    }

    /** Sample the climate axes at quart coordinates with the caller's terrain-relative depth. */
    static Climate.TargetPoint sampleAtDepth(Climate.Sampler sampler, int x, int y, int z, float depth) {
        var point = new DensityFunction.SinglePointContext(QuartPos.toBlock(x), QuartPos.toBlock(y), QuartPos.toBlock(z));
        return Climate.target((float) sampler.temperature().compute(point), (float) sampler.humidity().compute(point),
                (float) sampler.continentalness().compute(point), (float) sampler.erosion().compute(point), depth,
                (float) sampler.weirdness().compute(point));
    }

    /** Pure depth-zero projection, restricted to surface climate cells. Does not calculate heights. */
    public Holder<Biome> surfaceBiome(int quartX, int quartZ) {
        return regions.biome(quartX, quartZ);
    }

    private double depth(int quartX, int quartY, int quartZ) {
        int y = QuartPos.toBlock(quartY);
        var column = column(quartX, quartZ);
        int floor = column.floor();
        double depth = (floor - y) / 128.0;
        // A discovery follows the ground, fades out in the air, and rejoins normal underground depth below it.
        if (column.exposure() > 0 && y > floor - 80 && y < floor + 12) {
            depth += 0.42 * column.exposure() * LandscapeNoise.smooth(floor - 80, floor - 32, y)
                    * (1 - LandscapeNoise.smooth(floor + 2, floor + 12, y));
        }
        return LandscapeNoise.clamp(depth, -2, 2);
    }

    private double exposedStrength(int x, int z, int floor) {
        return floor > settings.seaLevel() + 4 && floor < heightAccessor.getMaxBuildHeight() - 16
                && seed.model.sample(x, z).continentalness() > 0.05
                ? seed.model.exposedCaveStrength(x, z) : 0;
    }

    private record Column(int floor, double exposure) {}

    /** Conservatively cover the horizontal footprint of vanilla's seeded 3D biome zoom. */
    private Column column(int quartX, int quartZ) {
        var cache = caches.get();
        long key = ChunkPos.asLong(quartX, quartZ);
        var cached = cache.columns.getAndMoveToFirst(key);
        if (cached != null) return cached;
        int height = Integer.MAX_VALUE;
        // A chosen quart cell can serve positions from two blocks before it through five blocks after it.
        // Using the surrounding floor prevents a high neighboring slope from painting cave biome into valley air.
        for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 2; dz++)
            height = Math.min(height, predictedHeight(quartX + dx, quartZ + dz));
        var result = new Column(height, exposedStrength(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ), height));
        cache.columns.putAndMoveToFirst(key, result);
        if (cache.columns.size() > CACHE_SIZE) cache.columns.removeLast();
        return result;
    }

    private int predictedHeight(int quartX, int quartZ) {
        var cache = caches.get();
        long key = ChunkPos.asLong(quartX, quartZ);
        int height = cache.heights.getAndMoveToFirst(key);
        if (height != Integer.MIN_VALUE) return height;
        int x = quartX * 4, z = quartZ * 4;
        height = noiseHeight(quartX, quartZ);
        var biome = surfaceManager.getBiome(new BlockPos(x, 0, z));
        var components = terrain(biome);
        if (!components.isEmpty()) {
            long chunk = ChunkPos.asLong(x >> 4, z >> 4);
            var plan = cache.plans.computeIfAbsent(chunk, ignored -> new Plan(x & ~15, z & ~15));
            for (var config : components) {
                height = LandscapeHeight.target(config, x, z, height, settings.seaLevel(), cache.noise,
                        plan.edge(config, surfaceManager::getBiome, this::terrain).applyAsDouble(new BlockPos(x, 0, z)));
                height = Math.clamp(height, heightAccessor.getMinBuildHeight() + 4, heightAccessor.getMaxBuildHeight() - 2);
            }
        }
        remember(cache.heights, key, height);
        return height;
    }

    private int noiseHeight(int quartX, int quartZ) {
        return noiseHeights.getUnchecked(ChunkPos.asLong(quartX >> 2, quartZ >> 2))[(quartX & 3) * 4 + (quartZ & 3)];
    }

    private int[] noiseHeights(int x0, int z0) {
        var noiseSettings = settings.noiseSettings();
        int width = noiseSettings.getCellWidth(), height = noiseSettings.getCellHeight();
        int minimumCell = Math.floorDiv(noiseSettings.minY(), height);
        var water = new Aquifer.FluidStatus(settings.seaLevel(), settings.defaultFluid());
        var lava = new Aquifer.FluidStatus(-54, Blocks.LAVA.defaultBlockState());
        var noise = CalanchiTerrain.withNoise(source, state, Blender.empty(),
                () -> new HeightNoise(state, settings, x0, z0, (x, y, z) -> y < Math.min(-54, settings.seaLevel()) ? lava : water));
        int[] heights = new int[16];
        Arrays.fill(heights, noiseSettings.minY());
        var opaque = net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG.isOpaque();
        noise.initializeForFirstCellX();
        for (int cellX = 0; cellX < 16 / width; cellX++) {
            noise.advanceCellX(cellX);
            for (int offsetX = 0; offsetX < width; offsetX += 4) for (int qz = 0; qz < 4; qz++) {
                int x = x0 + cellX * width + offsetX, z = z0 + qz * 4;
                int index = ((x - x0) / 4) * 4 + qz;
                column: for (int cellY = noiseSettings.height() / height - 1; cellY >= 0; cellY--) {
                    noise.selectCellYZ(cellY, (qz * 4) / width);
                    for (int dy = height - 1; dy >= 0; dy--) {
                        int y = (minimumCell + cellY) * height + dy;
                        noise.updateForY(y, (double) dy / height);
                        noise.updateForX(x, (double) offsetX / width);
                        noise.updateForZ(z, (double) ((qz * 4) % width) / width);
                        var block = noise.sample();
                        if (opaque.test(block == null ? settings.defaultBlock() : block)) {
                            heights[index] = y + 1;
                            break column;
                        }
                    }
                }
            }
            noise.swapSlices();
        }
        noise.stopInterpolation();
        return heights;
    }

    private static final class HeightNoise extends NoiseChunk {
        private static final DensityFunctions.BeardifierOrMarker NO_STRUCTURES = new DensityFunctions.BeardifierOrMarker() {
            @Override public double compute(net.minecraft.world.level.levelgen.DensityFunction.FunctionContext context) { return 0; }
            @Override public double minValue() { return 0; }
            @Override public double maxValue() { return 0; }
            @Override public net.minecraft.util.KeyDispatchDataCodec<? extends net.minecraft.world.level.levelgen.DensityFunction> codec() {
                return DensityFunctions.BeardifierOrMarker.CODEC;
            }
        };
        HeightNoise(RandomState state, NoiseGeneratorSettings settings, int x, int z, Aquifer.FluidPicker fluids) {
            super(16 / settings.noiseSettings().getCellWidth(), state, x, z, settings.noiseSettings(),
                    NO_STRUCTURES, settings, fluids, Blender.empty());
        }
        BlockState sample() { return getInterpolatedState(); }
    }

    private List<LandscapeFeature.Config> terrain(Holder<Biome> biome) {
        return terrainByBiome.computeIfAbsent(biome, holder -> holder.value().getGenerationSettings().features().stream()
                .flatMap(net.minecraft.core.HolderSet::stream)
                .map(feature -> feature.value().feature().value().config())
                .filter(config -> config instanceof LandscapeFeature.Config landscape
                        && landscape.component().stage == LandscapeFeature.Stage.TERRAIN)
                .map(config -> (LandscapeFeature.Config) config).distinct().toList());
    }

    private static void remember(Long2IntLinkedOpenHashMap map, long key, int value) {
        map.putAndMoveToFirst(key, value);
        if (map.size() > CACHE_SIZE) map.removeLastInt();
    }

    // Values on persistent generation workers must not retain a world, source, sampler, or their ThreadLocal key.
    private static final class Cache {
        final Long2IntLinkedOpenHashMap heights = new Long2IntLinkedOpenHashMap();
        final Long2ObjectLinkedOpenHashMap<Column> columns = new Long2ObjectLinkedOpenHashMap<>();
        final LandscapeNoise noise;
        final Map<Long, Plan> plans = new LinkedHashMap<>(16, 0.75F, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, Plan> eldest) { return size() > 64; }
        };

        Cache(long seed) {
            noise = new LandscapeNoise(seed);
            heights.defaultReturnValue(Integer.MIN_VALUE);
        }
    }

    private static final class Plan {
        private final int x, z;
        private final Map<LandscapeFeature.Config, ToDoubleFunction<BlockPos>> edges = new HashMap<>();

        Plan(int x, int z) { this.x = x; this.z = z; }

        ToDoubleFunction<BlockPos> edge(LandscapeFeature.Config config, Function<BlockPos, Holder<Biome>> surfaceQuery,
                Function<Holder<Biome>, List<LandscapeFeature.Config>> terrain) {
            return edges.computeIfAbsent(config, current -> {
                int radius = LandscapeHeight.blendRadius(current.component());
                if (radius == 0) return pos -> 1;
                Map<Holder<Biome>, Boolean> matches = new HashMap<>();
                return SurfaceFeatureBiomes.edgeWeights(pos -> matches.computeIfAbsent(surfaceQuery.apply(pos), biome ->
                        terrain.apply(biome).stream().anyMatch(other -> current.component() == LandscapeFeature.Component.WETLAND_CHANNELS
                                ? other.component() == current.component() : other.equals(current))), x, z, 0, radius);
            });
        }
    }
}
