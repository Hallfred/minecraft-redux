package com.haugen.redux.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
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

    /** Surface ecology must not turn into a cave biome as a terrain pass lowers the ground. */
    public static Function<BlockPos, Holder<Biome>> surfaceQuery(WorldGenLevel world, ChunkGenerator generator) {
        if (!(generator.getBiomeSource() instanceof net.minecraft.world.level.biome.MultiNoiseBiomeSource source)) return query(world, generator);
        Pass pass = CURRENT.get();
        if (pass != null && pass.world == world && pass.generator == generator && pass.surfaceQuery != null) return pass.surfaceQuery;
        var sampler = world.getLevel().getChunkSource().randomState().sampler();
        var continental = com.haugen.redux.worldgen.continent.ContinentalClimate.seed(sampler);
        var manager = world.getBiomeManager().withDifferentSource(new CachedNoiseBiomeSource((x, y, z) -> {
            if (continental != null) return continental.surface(source).surfaceBiome(x, z);
            var climate = sampler.sample(x, 0, z);
            return source.getNoiseBiome(new net.minecraft.world.level.biome.Climate.TargetPoint(climate.temperature(), climate.humidity(),
                    climate.continentalness(), climate.erosion(), 0, climate.weirdness()));
        }));
        Function<BlockPos, Holder<Biome>> result = pos -> manager.getBiome(pos.atY(0));
        if (pass != null && pass.world == world && pass.generator == generator) pass.surfaceQuery = result;
        return result;
    }

    private static Function<BlockPos, Holder<Biome>> create(WorldGenLevel world, ChunkGenerator generator) {
        var source = generator.getBiomeSource();
        if (source instanceof net.minecraft.world.level.biome.FixedBiomeSource) {
            var biome = source.possibleBiomes().iterator().next();
            return world.getBiomeManager().withDifferentSource((x, y, z) -> biome)::getBiome;
        }
        var sampler = world.getLevel().getChunkSource().randomState().sampler();
        // Preserve vanilla's seeded biome zoom, without requesting BIOMES status on distant chunks.
        var manager = world.getBiomeManager().withDifferentSource(new CachedNoiseBiomeSource(
                (x, y, z) -> source.getNoiseBiome(x, y, z, sampler)));
        return manager::getBiome;
    }

    private LandscapeBiomes() {}
}
