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

    private static Function<BlockPos, Holder<Biome>> create(WorldGenLevel world, ChunkGenerator generator) {
        var sampler = world.getLevel().getChunkSource().randomState().sampler();
        var source = generator.getBiomeSource();
        // Preserve vanilla's seeded biome zoom, without requesting BIOMES status on distant chunks.
        var manager = world.getBiomeManager().withDifferentSource(new CachedNoiseBiomeSource(
                (x, y, z) -> source.getNoiseBiome(x, y, z, sampler)));
        return manager::getBiome;
    }

    private LandscapeBiomes() {}
}
