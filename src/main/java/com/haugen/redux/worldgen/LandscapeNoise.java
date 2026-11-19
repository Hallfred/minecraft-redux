package com.haugen.redux.worldgen;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** World-coordinate fields: independent of chunk borders, feature RNG and generation order. */
final class LandscapeNoise {
    private record Noise(long seed, SimplexNoise broad, SimplexNoise detail) {}
    // One seed per worker; these kernels retain no world or chunk references.
    private static final ThreadLocal<Noise> NOISE = new ThreadLocal<>();
    private final SimplexNoise broad;
    private final SimplexNoise detail;
    private final long seed;
    // Per-placement cache: never shared across generation workers or world seeds.
    private final it.unimi.dsi.fastutil.longs.Long2ObjectMap<double[]> warps = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();

    LandscapeNoise(long seed) {
        this.seed = seed;
        Noise noise = NOISE.get();
        if (noise == null || noise.seed() != seed) {
            noise = new Noise(seed, new SimplexNoise(RandomSource.create(seed ^ 0x6C616E6473636170L)),
                    new SimplexNoise(RandomSource.create(seed ^ 0x736564696D656E74L)));
            NOISE.set(noise);
        }
        broad = noise.broad();
        detail = noise.detail();
    }
    double field(double x, double z, double scale, int channel) {
        double[] warp;
        if (x == (int)x && z == (int)z) {
            long key = net.minecraft.world.level.ChunkPos.asLong((int)x, (int)z);
            warp = warps.get(key);
            if (warp == null) {
                warp = warp(x, z);
                if (warps.size() < 4096) warps.put(key, warp);
            }
        } else warp = warp(x, z);
        double warpX = warp[0], warpZ = warp[1];
        double u = (x + warpX) / scale + channel * 37.13;
        double v = (z + warpZ) / scale - channel * 19.71;
        return (broad.getValue(u, v) + 0.35 * detail.getValue(u * 2, v * 2)
                + 0.12 * detail.getValue(u * 4, v * 4)) / 1.47;
    }
    private double[] warp(double x, double z) {
        return new double[]{broad.getValue(x / 180.0 + 31, z / 180.0) * 12,
                broad.getValue(x / 180.0, z / 180.0 - 47) * 12};
    }
    double unit(double x, double z, double scale, int channel) {
        return clamp(0.5 + field(x, z, scale, channel) * 0.9, 0, 1);
    }
    double detail2D(double x, double z) { return detail.getValue(x, z); }
    int depth(int x, int z, int channel) { return 1 + (int)Math.floor(unit(x, z, 23, channel) * 6); }
    double chance(int x, int z, int channel) {
        long hash = seed ^ (long)x * 341873128712L ^ (long)z * 132897987541L ^ (long)channel * 0x9E3779B97F4A7C15L;
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        return ((hash ^ (hash >>> 31)) >>> 11) * 0x1.0p-53;
    }
    static double smooth(double min, double max, double value) {
        double t = clamp((value - min) / (max - min), 0, 1);
        return t * t * (3 - 2 * t);
    }
    static double mix(double a, double b, double t) { return a + (b - a) * t; }
    static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
}
