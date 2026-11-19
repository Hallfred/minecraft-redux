package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.worldgen.continent.ContinentalClimate;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.function.Supplier;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import static com.haugen.redux.worldgen.LandscapeNoise.*;

/** Biome-local density shared by chunk filling, aquifers and base-column queries. */
public final class CalanchiTerrain {
    private static final ThreadLocal<CalanchiTerrain> CONSTRUCTION = new ThreadLocal<>();
    private static final int GRID = 8;
    private static final int FEATHER = 12;
    private static final int COVE_SIZE = 144;
    private static final Blend OUTSIDE = new Blend(0, 0, 0);
    private static final Blend CORE = new Blend(1, 0, 0);
    private static final Blend FLATS = new Blend(0, 1, 0);
    private static final Blend CREST = new Blend(0, 0, 1);
    private static final Column UNCHANGED = new Column(0, 0);

    private final MultiNoiseBiomeSource source;
    private final RandomState state;
    private final Blender blender;
    private final LandscapeNoise noise;
    private final SurfaceClimate continental;
    private final Long2ObjectOpenHashMap<Blend> grid = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<Column> columns = new Long2ObjectOpenHashMap<>();

    private record Blend(double core, double flats, double crest) {
        double weight() { return core + flats + crest; }
        Blend lerp(Blend other, double t) {
            return new Blend(mix(core, other.core, t), mix(flats, other.flats, t), mix(crest, other.crest, t));
        }
    }

    private record Column(double weight, double surface) {}

    private CalanchiTerrain(MultiNoiseBiomeSource source, RandomState state, Blender blender) {
        this.source = source;
        this.state = state;
        this.blender = blender;
        this.noise = new LandscapeNoise(state.getOrCreateRandomFactory(MinecraftRedux.id("calanchi")).at(0, 0, 0).nextLong());
        var continent = ContinentalClimate.seed(state.sampler());
        continental = continent == null ? null : continent.surface(source);
    }

    public static <T> T withNoise(BiomeSource source, RandomState state, Blender blender, Supplier<T> action) {
        var previous = CONSTRUCTION.get();
        try {
            if (source instanceof MultiNoiseBiomeSource multi && source.possibleBiomes().stream().anyMatch(biome ->
                    biome.is(ReduxBiomes.CALANCHI) || biome.is(ReduxBiomes.BIANCANE_FLATS) || biome.is(ReduxBiomes.CALANCHI_CREST))) {
                CONSTRUCTION.set(new CalanchiTerrain(multi, state, blender));
            } else CONSTRUCTION.remove();
            return action.get();
        } finally {
            if (previous == null) CONSTRUCTION.remove();
            else CONSTRUCTION.set(previous);
        }
    }

    public static DensityFunction shape(DensityFunction vanilla, boolean preliminary) {
        var terrain = CONSTRUCTION.get();
        return terrain == null ? vanilla : new ShapedDensity(vanilla, terrain, preliminary);
    }

    private record ShapedDensity(DensityFunction vanilla, CalanchiTerrain terrain, boolean preliminary)
            implements DensityFunction.SimpleFunction {
        @Override public double compute(FunctionContext context) {
            int y = context.blockY();
            if (y <= 47) return vanilla.compute(context);
            int x = context.blockX(), z = context.blockZ();
            Column column = terrain.columnAt(x, z);
            if (column.weight() == 0) return vanilla.compute(context);
            double target = (column.surface() - y - 0.5) / 12;
            if (preliminary) target += 0.42;
            double influence = column.weight() * smooth(47, 62, y);
            return influence >= 1 ? target : mix(vanilla.compute(context), target, influence);
        }

        @Override public double minValue() { return Math.min(-64, vanilla.minValue()); }
        @Override public double maxValue() { return Math.max(64, vanilla.maxValue()); }
        @Override public net.minecraft.util.KeyDispatchDataCodec<? extends DensityFunction> codec() { return vanilla.codec(); }
    }

    private Column columnAt(int x, int z) {
        return columns.computeIfAbsent(ChunkPos.asLong(x, z), key -> column(x, z));
    }

    private Column column(int x, int z) {
        int gx = Math.floorDiv(x, GRID), gz = Math.floorDiv(z, GRID);
        double tx = Math.floorMod(x, GRID) / (double) GRID;
        double tz = Math.floorMod(z, GRID) / (double) GRID;
        Blend blend = node(gx, gz).lerp(node(gx + 1, gz), tx)
                .lerp(node(gx, gz + 1).lerp(node(gx + 1, gz + 1), tx), tz);
        double total = blend.weight();
        if (total == 0) return UNCHANGED;
        double influence = smooth(0.06, 0.94, total);
        if (blender != Blender.empty()) influence *= blender.blendOffsetAndFactor(x, z).alpha();
        if (influence == 0) return UNCHANGED;

        // Interpolate broad climate from the raw router to avoid quart-wide steps on exposed rock.
        var point = new DensityFunction.SinglePointContext(x, 0, z);
        double erosion = state.router().erosion().compute(point);
        double weirdness = state.router().ridges().compute(point);
        double pv = 1 - 3 * Math.abs(Math.abs(weirdness) - 2.0 / 3);
        double sediment = 70 + 2 * noise.field(x, z, 75, 96);
        double wadi = smooth(0.05, 0.28, 0.28 - Math.abs(noise.field(x, z, 64, 97))) * 3.3;
        double floor = sediment - wadi;
        double headwall = headwall(x, z);
        double relief = (24 + 38 * smooth(0.05, 0.82, pv)) * mix(1.10, 0.81, smooth(-0.8, 0.15, erosion));
        double warp = noise.field(x, z, 51, 98) * 10;
        double u = (x * 0.86 - z * 0.50 + warp) / 19;
        double v = (x * 0.50 + z * 0.86) / 66;
        double rills = 1 - Math.abs(noise.detail2D(u, v));
        // Keep the incision on the slopes so neighboring flutes join into an uninterrupted rim.
        double incision = smooth(0.08, 0.48, headwall) * (1 - smooth(0.61, 0.94, headwall));
        double core = floor + relief * headwall - rills * rills * 13 * incision;
        double flats = floor + domes(x, z);
        double crest = 108 + 7 * smooth(0.75, 1, pv) + noise.field(x, z, 90, 99) * 5;
        double top = (blend.core() * core + blend.flats() * flats + blend.crest() * crest) / total;
        return new Column(influence, top);
    }

    private Blend node(int x, int z) {
        return grid.computeIfAbsent(ChunkPos.asLong(x, z), key -> {
            int bx = x * GRID, bz = z * GRID;
            Blend center = classify(bx, bz);
            Blend sides = classify(bx - FEATHER, bz).lerp(classify(bx + FEATHER, bz), 0.5)
                    .lerp(classify(bx, bz - FEATHER).lerp(classify(bx, bz + FEATHER), 0.5), 0.5);
            return center.lerp(sides, 0.48);
        });
    }

    private Blend classify(int x, int z) {
        int qx = QuartPos.fromBlock(x), qz = QuartPos.fromBlock(z);
        var biome = continental == null ? vanillaSurfaceBiome(qx, qz) : continental.surfaceBiome(qx, qz);
        if (biome.is(ReduxBiomes.CALANCHI)) return CORE;
        if (biome.is(ReduxBiomes.BIANCANE_FLATS)) return FLATS;
        if (biome.is(ReduxBiomes.CALANCHI_CREST)) return CREST;
        return OUTSIDE;
    }

    private net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> vanillaSurfaceBiome(int x, int z) {
        return source.getNoiseBiome(SurfaceClimate.sampleAtDepth(state.sampler(), x, 0, z, 0));
    }

    private double headwall(int x, int z) {
        int cx = Math.floorDiv(x, COVE_SIZE), cz = Math.floorDiv(z, COVE_SIZE);
        double dx = (x - cx * (double) COVE_SIZE) / (COVE_SIZE / 2.0) - 1 + noise.field(x, z, 67, 100) * 0.13;
        double dz = (z - cz * (double) COVE_SIZE) / (COVE_SIZE / 2.0) - 1 + noise.field(x, z, 71, 101) * 0.13;
        double distance = Math.hypot(dx, dz);
        double angle = noise.chance(cx, cz, 102) * Math.TAU;
        double upslope = (dx * Math.cos(angle) + dz * Math.sin(angle)) / Math.max(0.01, distance);
        double rim = smooth(0.34, 0.79, distance) * smooth(-0.8, -0.05, upslope);
        double hills = smooth(-0.48, 0.51, noise.field(x, z, 97, 103));
        return mix(hills, rim, 1 - smooth(0.72, 0.86, distance));
    }

    private double domes(int x, int z) {
        int size = 26;
        int cx = Math.floorDiv(x, size), cz = Math.floorDiv(z, size);
        if (noise.chance(cx, cz, 104) < 0.38) return 0;
        double centerX = cx * (double) size + 10 + noise.chance(cx, cz, 105) * 6;
        double centerZ = cz * (double) size + 10 + noise.chance(cx, cz, 106) * 6;
        double radius = 5 + noise.chance(cx, cz, 107) * 4;
        double distance = Math.hypot(x - centerX, z - centerZ);
        return (4 + 6 * noise.chance(cx, cz, 108)) * (1 - smooth(0, radius, distance));
    }
}
