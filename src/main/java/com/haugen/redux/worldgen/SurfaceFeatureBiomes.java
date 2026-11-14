package com.haugen.redux.worldgen;

import java.util.HashMap;
import java.util.function.Predicate;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/** Chunk passes sample surface membership, even when the decoration origin is in a cave biome. */
final class SurfaceFeatureBiomes {
    /** A full 2D distance field avoids ray-sampling discontinuities at corners and narrow biome tongues. */
    static java.util.function.ToDoubleFunction<BlockPos> edgeWeights(Predicate<BlockPos> allowed, int x0, int z0, int y, int radius) {
        int size = 16 + radius * 2;
        double[] distance = new double[size * size];
        for (int z = 0; z < size; z++) for (int x = 0; x < size; x++)
            distance[z * size + x] = allowed.test(new BlockPos(x0 + x - radius, y, z0 + z - radius)) ? radius + 1 : 0;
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
        return pos -> LandscapeNoise.smooth(0, radius,
                distance[(pos.getZ() - z0 + radius) * size + pos.getX() - x0 + radius] - 1);
    }

    static Predicate<BlockPos> matching(FeaturePlaceContext<?> context) {
        return matching(context, false);
    }

    /** Compatible channel depths share a floodplain boundary, while retaining separate placement lists. */
    static Predicate<BlockPos> family(FeaturePlaceContext<LandscapeFeature.Config> context) {
        return matching(context, true);
    }

    private static Predicate<BlockPos> matching(FeaturePlaceContext<?> context, boolean family) {
        boolean terrain = context.config() instanceof LandscapeFeature.Config config
                && config.component().stage == LandscapeFeature.Stage.TERRAIN;
        Function<BlockPos, Holder<Biome>> query = context.chunkGenerator() == null ? context.level()::getBiome
                : terrain ? LandscapeBiomes.surfaceQuery(context.level(), context.chunkGenerator())
                : LandscapeBiomes.query(context.level(), context.chunkGenerator());
        var matches = new HashMap<Holder<Biome>, Boolean>();
        return pos -> matches.computeIfAbsent(query.apply(pos), biome ->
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

    private SurfaceFeatureBiomes() {}
}
