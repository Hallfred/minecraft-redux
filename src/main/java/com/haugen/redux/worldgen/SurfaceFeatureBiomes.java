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
    static Predicate<BlockPos> matching(FeaturePlaceContext<?> context) {
        return matching(context, false);
    }

    /** Compatible channel depths share a floodplain boundary, while retaining separate placement lists. */
    static Predicate<BlockPos> family(FeaturePlaceContext<LandscapeFeature.Config> context) {
        return matching(context, true);
    }

    private static Predicate<BlockPos> matching(FeaturePlaceContext<?> context, boolean family) {
        Function<BlockPos, Holder<Biome>> query = context.chunkGenerator() == null ? context.level()::getBiome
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
