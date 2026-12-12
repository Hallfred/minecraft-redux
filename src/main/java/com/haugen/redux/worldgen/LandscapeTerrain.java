package com.haugen.redux.worldgen;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** Complete chunk-local landforms before any neighboring chunk can place vegetation here. */
public final class LandscapeTerrain {
    // Biome encounter order breaks ties in FeatureSorter. Only immutable lists cross workers.
    private final NoiseBasedChunkGenerator generator;
    private final LoadingCache<List<Holder<Biome>>, List<ConfiguredFeature<?, ?>>> plans =
            CacheBuilder.newBuilder().maximumSize(512).build(CacheLoader.from(this::compile));

    public LandscapeTerrain(NoiseBasedChunkGenerator generator) {
        this.generator = generator;
    }

    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);
    public static boolean active() { return ACTIVE.get(); }

    public static void sealWaterline(WorldGenRegion world, ChunkAccess chunk) {
        if (!(chunk instanceof ProtoChunk proto)) return;
        var carves = proto.getCarvingMask(GenerationStep.Carving.AIR);
        if (carves == null) return;
        int waterline = world.getSeaLevel() - 1;
        if (waterline - 4 < chunk.getMinBuildHeight() || waterline + 1 >= chunk.getMaxBuildHeight()) return;
        var origin = chunk.getPos().getWorldPosition();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            var surface = origin.offset(x, waterline, z);
            // Work after adjacent chunks finish carving and before any ponds or plants are placed.
            // Repair only carved air touching a surface-water column, leaving deeper cave mouths open.
            for (int y = waterline - 3; y <= waterline + 1; y++) {
                if (!carves.get(x, y, z)) continue;
                var pos = surface.atY(y);
                if (!chunk.getBlockState(pos).isAir()) continue;
                boolean leaks = source(world, pos.above()) && (source(world, surface) || source(world, surface.above()));
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (leaks) break;
                    leaks = source(world, pos.relative(side))
                            && (y >= waterline || source(world, surface.relative(side)));
                }
                if (!leaks) continue;
                var biome = world.getBiome(pos);
                var bank = biome.is(net.minecraft.tags.BiomeTags.IS_BADLANDS) ? Blocks.TERRACOTTA
                        : biome.is(net.minecraft.world.level.biome.Biomes.DESERT)
                            || biome.is(com.haugen.redux.MinecraftRedux.id("desert_oasis"))
                            || biome.is(com.haugen.redux.MinecraftRedux.id("sandstone_valley")) ? Blocks.SANDSTONE
                        : biome.is(com.haugen.redux.MinecraftRedux.id("bamboo_wetlands"))
                            || biome.is(com.haugen.redux.registry.ReduxBiomes.MARSHLANDS) ? Blocks.MUD : Blocks.STONE;
                chunk.setBlockState(pos, bank.defaultBlockState(), false);
            }
        }
    }

    private static boolean source(WorldGenRegion world, BlockPos pos) {
        var fluid = world.getFluidState(pos);
        return fluid.isSource() && fluid.is(FluidTags.WATER);
    }

    private List<ConfiguredFeature<?, ?>> compile(List<Holder<Biome>> biomes) {
        boolean needed = biomes.stream().flatMap(biome -> generator.getBiomeGenerationSettings(biome).features().stream())
                .flatMap(net.minecraft.core.HolderSet::stream)
                .anyMatch(placed -> terrain(placed.value().feature().value().config()));
        if (!needed) return List.of();

        // Non-terrain features can impose ordering dependencies between landforms.
        var steps = FeatureSorter.buildFeaturesPerStep(biomes,
                biome -> generator.getBiomeGenerationSettings(biome).features(), true);
        var ordered = new java.util.ArrayList<ConfiguredFeature<?, ?>>();
        for (var step : steps) for (var placed : step.features()) {
            var feature = placed.feature().value();
            if (terrain(feature.config())) ordered.add(feature);
        }
        return List.copyOf(ordered);
    }

    public void build(WorldGenRegion world, StructureManager structures, ChunkAccess chunk) {
        try (var biomes = LandscapeBiomes.begin(world, generator)) {
            var query = LandscapeBiomes.surfaceQuery(world, generator);
            var origin = chunk.getPos().getWorldPosition();
            var plan = plans.getUnchecked(selectBiomes(query, origin));
            if (plan.isEmpty()) return;
            ACTIVE.set(true);
            try (var clearance = StructureClearance.begin(world, chunk.getPos(), structures)) {
                long seed = world.getSeed() ^ chunk.getPos().toLong();
                for (var feature : plan) feature.place(world, generator, RandomSource.create(seed), origin);
                Heightmap.primeHeightmaps(chunk, java.util.Set.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG,
                        Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING,
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES));
            } finally { ACTIVE.remove(); }
        }
    }

    private static List<Holder<Biome>> selectBiomes(Function<BlockPos, Holder<Biome>> query, BlockPos origin) {
        if (query instanceof LandscapeBiomes.Surface surface) {
            var uniform = surface.uniformBiome(origin.getX(), origin.getZ());
            if (uniform != null) return List.of(uniform);
        }
        var selected = new ObjectArraySet<Holder<Biome>>(4);
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            selected.add(query.apply(cursor.setWithOffset(origin, x, 0, z)));
        }
        return List.copyOf(selected);
    }

    private static boolean terrain(Object config) {
        return config instanceof LandscapeFeature.Config landscape && landscape.component().stage == LandscapeFeature.Stage.TERRAIN;
    }
}
