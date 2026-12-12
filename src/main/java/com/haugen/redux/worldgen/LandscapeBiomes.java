package com.haugen.redux.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkGenerator;

import java.util.function.Function;

/** Shares immutable climate samples only for the lifetime of one decoration pass. */
public final class LandscapeBiomes {
    private static final ThreadLocal<Pass> CURRENT = new ThreadLocal<>();

    private static final class Pass {
        final WorldGenLevel world;
        final ChunkGenerator generator;
        Function<BlockPos, Holder<Biome>> query;
        Function<BlockPos, Holder<Biome>> surfaceQuery;

        Pass(WorldGenLevel world, ChunkGenerator generator) {
            this.world = world;
            this.generator = generator;
        }
    }

    public interface Scope extends AutoCloseable { @Override void close(); }

    public static Scope begin(WorldGenLevel world, ChunkGenerator generator) {
        Pass previous = CURRENT.get();
        CURRENT.set(new Pass(world, generator));
        return () -> {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        };
    }

    public static Function<BlockPos, Holder<Biome>> query(WorldGenLevel world, ChunkGenerator generator) {
        Pass pass = CURRENT.get();
        if (pass == null || pass.world != world || pass.generator != generator) return create(world, generator);
        // Most chunks do not invoke a Redux landscape feature; allocate sample arrays lazily.
        if (pass.query == null) pass.query = create(world, generator);
        return pass.query;
    }

    /** The underlying quart lookup ignores Y, while the seeded zoom always runs at Y=0. */
    record Surface(BiomeManager manager) implements Function<BlockPos, Holder<Biome>> {
        @Override public Holder<Biome> apply(BlockPos pos) {
            return manager.getBiome(pos.getY() == 0 ? pos : pos.atY(0));
        }

        static int lowerQuart(int block) {
            return QuartPos.fromBlock(block - 2);
        }

        // A single matching quart is insufficient near boundaries. Inspect every possible
        // zoom corner before skipping the block-by-block scan.
        Holder<Biome> uniformBiome(int x, int z) {
            int minX = lowerQuart(x), minZ = lowerQuart(z);
            int maxX = lowerQuart(x + 15) + 1, maxZ = lowerQuart(z + 15) + 1;
            var first = manager.getNoiseBiomeAtQuart(minX, 0, minZ);
            for (int qx = minX; qx <= maxX; qx++) for (int qz = minZ; qz <= maxZ; qz++) {
                if (manager.getNoiseBiomeAtQuart(qx, 0, qz) != first) return null;
            }
            return first;
        }
    }

    /** Surface ecology must not turn into a cave biome as a terrain pass lowers the ground. */
    public static Function<BlockPos, Holder<Biome>> surfaceQuery(WorldGenLevel world, ChunkGenerator generator) {
        if (!(generator.getBiomeSource() instanceof net.minecraft.world.level.biome.MultiNoiseBiomeSource source)) return query(world, generator);
        Pass pass = CURRENT.get();
        if (pass != null && pass.world == world && pass.generator == generator && pass.surfaceQuery != null) return pass.surfaceQuery;
        var sampler = world.getLevel().getChunkSource().randomState().sampler();
        var continental = com.haugen.redux.worldgen.continent.ContinentalClimate.seed(sampler);
        var surface = continental == null ? null : continental.surface(source);
        var manager = world.getBiomeManager().withDifferentSource(new CachedNoiseBiomeSource((x, y, z) -> {
            if (surface != null) return surface.surfaceBiome(x, z);
            var climate = sampler.sample(x, 0, z);
            return source.getNoiseBiome(new net.minecraft.world.level.biome.Climate.TargetPoint(climate.temperature(), climate.humidity(),
                    climate.continentalness(), climate.erosion(), 0, climate.weirdness()));
        }));
        // Only prefetch neighboring quarts for our deterministic surface palette. Other
        // multi-noise sources keep their original lookup order, including climate ties.
        Function<BlockPos, Holder<Biome>> result = surface == null
                ? pos -> manager.getBiome(pos.atY(0)) : new Surface(manager);
        if (pass != null && pass.world == world && pass.generator == generator) pass.surfaceQuery = result;
        return result;
    }

    private static Function<BlockPos, Holder<Biome>> create(WorldGenLevel world, ChunkGenerator generator) {
        var source = generator.getBiomeSource();
        if (source instanceof net.minecraft.world.level.biome.FixedBiomeSource) {
            var biome = source.possibleBiomes().iterator().next();
            return pos -> biome;
        }
        var sampler = world.getLevel().getChunkSource().randomState().sampler();
        // Preserve vanilla's seeded biome zoom, without requesting BIOMES status on distant chunks.
        var manager = world.getBiomeManager().withDifferentSource(new CachedNoiseBiomeSource(
                (x, y, z) -> source.getNoiseBiome(x, y, z, sampler)));
        return manager::getBiome;
    }

    private LandscapeBiomes() {}
}
