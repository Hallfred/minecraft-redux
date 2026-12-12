package com.haugen.redux.worldgen;

import java.util.HashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/** Chunk passes sample surface membership, even when the decoration origin is in a cave biome. */
final class SurfaceFeatureBiomes implements Predicate<BlockPos> {
    private final Function<BlockPos, Holder<Biome>> query;
    private final Function<Holder<Biome>, Boolean> matches;
    private final HashMap<Holder<Biome>, Boolean> membership = new HashMap<>();

    SurfaceFeatureBiomes(Function<BlockPos, Holder<Biome>> query, Function<Holder<Biome>, Boolean> matches) {
        this.query = query;
        this.matches = matches;
    }

    @Override public boolean test(BlockPos pos) {
        return membership.computeIfAbsent(query.apply(pos), matches);
    }

    /** A full 2D distance field avoids ray-sampling discontinuities at corners and narrow biome tongues. */
    ToDoubleFunction<BlockPos> edgeWeights(int x0, int z0, int y, int radius) {
        int size = 16 + radius * 2;
        int left = x0 - radius, top = z0 - radius;
        double[] distance;
        if (query instanceof LandscapeBiomes.Surface surface) {
            // BiomeManager offsets each axis by two blocks, then selects one of eight quart
            // corners. For a height-independent source only four distinct X/Z choices remain.
            int qx = lowerQuart(left), qz = lowerQuart(top);
            int width = lowerQuart(left + size - 1) - qx + 2;
            int height = lowerQuart(top + size - 1) - qz + 2;
            boolean[] mask = new boolean[width * height];
            int inside = 0;
            for (int z = 0; z < height; z++) for (int x = 0; x < width; x++) {
                var biome = surface.manager().getNoiseBiomeAtQuart(qx + x, 0, qz + z);
                boolean allowed = membership.computeIfAbsent(biome, matches);
                mask[z * width + x] = allowed;
                if (allowed) inside++;
            }
            if (inside == 0) return pos -> 0;
            if (inside == mask.length) return pos -> 1;

            distance = new double[size * size];
            for (int z = 0; z < size; z++) for (int x = 0; x < size; x++) {
                int i = (lowerQuart(top + z) - qz) * width + lowerQuart(left + x) - qx;
                boolean allowed = mask[i];
                if (mask[i + 1] != allowed || mask[i + width] != allowed || mask[i + width + 1] != allowed)
                    allowed = test(new BlockPos(left + x, y, top + z));
                distance[z * size + x] = allowed ? radius + 1 : 0;
            }
        } else {
            distance = new double[size * size];
            for (int z = 0; z < size; z++) for (int x = 0; x < size; x++)
                distance[z * size + x] = test(new BlockPos(left + x, y, top + z)) ? radius + 1 : 0;
        }
        return blend(distance, size, x0, z0, radius);
    }

    private static int lowerQuart(int block) {
        return QuartPos.fromBlock(block - 2);
    }

    private static ToDoubleFunction<BlockPos> blend(double[] distance, int size, int x0, int z0, int radius) {
        double diagonal = Math.sqrt(2);
        for (int z = 0; z < size; z++) for (int x = 0; x < size; x++) {
            int i = z * size + x;
            if (x > 0) distance[i] = Math.min(distance[i], distance[i - 1] + 1);
            if (z > 0) {
                distance[i] = Math.min(distance[i], distance[i - size] + 1);
                if (x > 0) distance[i] = Math.min(distance[i], distance[i - size - 1] + diagonal);
                if (x + 1 < size) distance[i] = Math.min(distance[i], distance[i - size + 1] + diagonal);
            }
        }
        for (int z = size - 1; z >= 0; z--) for (int x = size - 1; x >= 0; x--) {
            int i = z * size + x;
            if (x + 1 < size) distance[i] = Math.min(distance[i], distance[i + 1] + 1);
            if (z + 1 < size) {
                distance[i] = Math.min(distance[i], distance[i + size] + 1);
                if (x > 0) distance[i] = Math.min(distance[i], distance[i + size - 1] + diagonal);
                if (x + 1 < size) distance[i] = Math.min(distance[i], distance[i + size + 1] + diagonal);
            }
        }
        // Only the central chunk is queried. Cached plans must not retain the padded field.
        double[] weights = new double[16 * 16];
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
            weights[z * 16 + x] = LandscapeNoise.smooth(0, radius, distance[(z + radius) * size + x + radius] - 1);
        return pos -> weights[(pos.getZ() - z0) * 16 + pos.getX() - x0];
    }

    static SurfaceFeatureBiomes matching(FeaturePlaceContext<?> context) {
        return matching(context, false);
    }

    /** Compatible channel depths share a floodplain boundary, while retaining separate placement lists. */
    static SurfaceFeatureBiomes family(FeaturePlaceContext<LandscapeFeature.Config> context) {
        return matching(context, true);
    }

    private static SurfaceFeatureBiomes matching(FeaturePlaceContext<?> context, boolean family) {
        boolean terrain = context.config() instanceof LandscapeFeature.Config config
                && config.component().stage == LandscapeFeature.Stage.TERRAIN;
        Function<BlockPos, Holder<Biome>> query = context.chunkGenerator() == null ? context.level()::getBiome
                : terrain ? LandscapeBiomes.surfaceQuery(context.level(), context.chunkGenerator())
                : LandscapeBiomes.query(context.level(), context.chunkGenerator());
        return new SurfaceFeatureBiomes(query, biome ->
                biome.value().getGenerationSettings().features().stream().flatMap(set -> set.stream())
                        .anyMatch(placed -> {
                            var configured = placed.value().feature().value();
                            var config = configured.config();
                            return family && config instanceof LandscapeFeature.Config other
                                    && context.config() instanceof LandscapeFeature.Config current
                                    ? other.component() == current.component()
                                    : context.topFeature().map(top -> top == configured)
                                            .orElseGet(() -> config.equals(context.config()));
                        }));
    }
}
