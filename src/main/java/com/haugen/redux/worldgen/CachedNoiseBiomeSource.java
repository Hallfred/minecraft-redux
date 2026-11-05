package com.haugen.redux.worldgen;

import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/** Fixed-size, thread-confined cache of quart-coordinate climate samples. */
public final class CachedNoiseBiomeSource implements BiomeManager.NoiseBiomeSource {
    private static final int SIZE = 1024;
    private final BiomeManager.NoiseBiomeSource source;
    private final int[] xs = new int[SIZE];
    private final int[] ys = new int[SIZE];
    private final int[] zs = new int[SIZE];
    private final Holder<Biome>[] biomes;

    @SuppressWarnings("unchecked")
    public CachedNoiseBiomeSource(BiomeManager.NoiseBiomeSource source) {
        this.source = source;
        biomes = (Holder<Biome>[]) new Holder<?>[SIZE];
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z) {
        int slot = HashCommon.mix(x * 31 * 31 + y * 31 + z) & (SIZE - 1);
        Holder<Biome> biome = biomes[slot];
        // Compare all coordinates: hash collisions and extreme heights must remain exact.
        if (biome != null && xs[slot] == x && ys[slot] == y && zs[slot] == z) return biome;
        biome = source.getNoiseBiome(x, y, z);
        xs[slot] = x;
        ys[slot] = y;
        zs[slot] = z;
        biomes[slot] = biome;
        return biome;
    }
}
