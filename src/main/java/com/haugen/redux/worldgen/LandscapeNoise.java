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
    // Terrain evaluates several channels consecutively at one column. Keep only that warp,
    // even when this instance lives for the entire lifetime of a climate worker.
    private double lastX = Double.NaN, lastZ, warpX, warpZ;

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
        if (x != lastX || z != lastZ) {
            warpX = broad.getValue(x / 180.0 + 31, z / 180.0) * 12;
            warpZ = broad.getValue(x / 180.0, z / 180.0 - 47) * 12;
            lastX = x;
            lastZ = z;
        }
        double u = (x + warpX) / scale + channel * 37.13;
        double v = (z + warpZ) / scale - channel * 19.71;
        return (broad.getValue(u, v) + 0.35 * detail.getValue(u * 2, v * 2)
                + 0.12 * detail.getValue(u * 4, v * 4)) / 1.47;
    }
    double unit(double x, double z, double scale, int channel) {
        return clamp(0.5 + field(x, z, scale, channel) * 0.9, 0, 1);
    }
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
