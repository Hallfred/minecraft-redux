package com.haugen.redux.worldgen;

import com.haugen.redux.registry.ReduxBiomes;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.*;
import java.util.function.Consumer;

/** Selected surface climate cells retain their original terrain and river boundaries. */
public final class ReduxBiomePlacement {
    public static boolean emit(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> output,
            ResourceKey<Biome> original, Climate.Parameter temperature, Climate.Parameter humidity,
            Climate.Parameter continents, Climate.Parameter erosion, Climate.Parameter weirdness, float offset) {
        float t = Climate.unquantizeCoord((temperature.min() + temperature.max()) / 2);
        float h = Climate.unquantizeCoord((humidity.min() + humidity.max()) / 2);
        float w = Climate.unquantizeCoord((weirdness.min() + weirdness.max()) / 2);
        if (taiga(original) && weirdness.max() > Climate.quantizeCoord(0.15F)
                && weirdness.min() < Climate.quantizeCoord(0.65F)) {
            long start = weirdness.min();
            // Two woodland skirts separate a treeless core from its parent taiga.
            for (long end : new long[]{Climate.quantizeCoord(0.15F), Climate.quantizeCoord(0.25F),
                    Climate.quantizeCoord(0.55F), Climate.quantizeCoord(0.65F), weirdness.max()}) {
                if (end <= start || end > weirdness.max()) continue;
                var selected = select(original, t, h, Climate.unquantizeCoord((start + end) / 2));
                for (float depth : new float[]{0, 1}) output.accept(Pair.of(Climate.parameters(temperature,
                        humidity, continents, erosion, Climate.Parameter.point(depth), new Climate.Parameter(start, end), offset), selected));
                start = end;
            }
            return true;
        }
        // Lowland cells are narrow: split their intervals so both vanilla wetlands and
        // their variants survive, rather than testing only the original midpoint.
        if (original.equals(Biomes.SWAMP) || original.equals(Biomes.MANGROVE_SWAMP)
                || original.equals(Biomes.BAMBOO_JUNGLE)) {
            long start = weirdness.min();
            for (long end : new long[]{Climate.quantizeCoord(-0.15F), Climate.quantizeCoord(0.15F),
                    Climate.quantizeCoord(0.4F), weirdness.max()}) {
                if (end <= start || end > weirdness.max()) continue;
                var selected = select(original, t, h, Climate.unquantizeCoord((start + end) / 2));
                for (float depth : new float[]{0, 1}) output.accept(Pair.of(Climate.parameters(temperature,
                        humidity, continents, erosion, Climate.Parameter.point(depth), new Climate.Parameter(start, end), offset), selected));
                start = end;
            }
            return true;
        }
        if (w > 0 && original.equals(Biomes.STONY_SHORE)) {
            long threshold = Climate.quantizeCoord(-0.15F);
            if (temperature.min() < threshold && temperature.max() > threshold) {
                for (float depth : new float[]{0, 1}) {
                    var level = Climate.Parameter.point(depth);
                    output.accept(Pair.of(Climate.parameters(new Climate.Parameter(temperature.min(), threshold),
                            humidity, continents, erosion, level, weirdness, offset), original));
                    output.accept(Pair.of(Climate.parameters(new Climate.Parameter(threshold, temperature.max()),
                            humidity, continents, erosion, level, weirdness, offset), ReduxBiomes.MARBLE_CLIFFS));
                }
                return true;
            }
        }
        var selected = select(original, t, h, w);
        if (selected.equals(original)) return false;
        for (float depth : new float[]{0, 1}) output.accept(Pair.of(Climate.parameters(temperature, humidity, continents, erosion, Climate.Parameter.point(depth), weirdness, offset), selected));
        return true;
    }

    public static ResourceKey<Biome> select(ResourceKey<Biome> original, float t, float h, float w) {
        if (taiga(original) && w > 0.15F && w < 0.65F)
            return w >= 0.25F && w <= 0.55F ? ReduxBiomes.TUNDRA : ReduxBiomes.LICHEN_WOODLANDS;
        if (original.equals(Biomes.SWAMP)) {
            if (w < -0.15F) return ReduxBiomes.MARSH;
            if (t >= 0.2F && w > 0.15F) return ReduxBiomes.BAMBOO_WETLANDS;
        }
        if (original.equals(Biomes.MANGROVE_SWAMP)) {
            if (w < -0.15F) return ReduxBiomes.TROPICAL_BASIN;
            if (w > 0.15F) return ReduxBiomes.BAMBOO_WETLANDS;
        }
        if (original.equals(Biomes.FOREST) && t > 0.2 && h <= 0.1 && w > 0) return ReduxBiomes.CYPRESS_FIELDS;
        if ((original.equals(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || original.equals(Biomes.OLD_GROWTH_PINE_TAIGA)
                || original.equals(Biomes.DARK_FOREST)) && w < -0.75 && h > 0.1) return ReduxBiomes.ANCIENT_FOREST;
        if (original.equals(Biomes.DARK_FOREST) && w > 0.25 && h > 0.3) return ReduxBiomes.PALE_GARDEN;
        if (original.equals(Biomes.BIRCH_FOREST) && w > 0.25) return ReduxBiomes.DAPPLED_FOREST;
        if (original.equals(Biomes.DESERT) && h < -0.1 && w > 0) return ReduxBiomes.SCORCHED_DUNES;
        if (original.equals(Biomes.STONY_SHORE) && t > -0.15 && w > 0) return ReduxBiomes.MARBLE_CLIFFS;
        if (original.equals(Biomes.MEADOW) && w < 0) return ReduxBiomes.ALPINE_MEADOWS;
        if ((original.equals(Biomes.JAGGED_PEAKS) || original.equals(Biomes.FROZEN_PEAKS) || original.equals(Biomes.STONY_PEAKS)) && w > 0)
            return ReduxBiomes.ALPINE_MASSIF;
        if ((original.equals(Biomes.SPARSE_JUNGLE) || original.equals(Biomes.JUNGLE)) && w > 0) return ReduxBiomes.TROPICAL_BASIN;
        if (original.equals(Biomes.BAMBOO_JUNGLE) && w > 0.4F) return ReduxBiomes.BAMBOO_WETLANDS;
        return original;
    }

    private static boolean taiga(ResourceKey<Biome> biome) {
        return biome.equals(Biomes.TAIGA) || biome.equals(Biomes.SNOWY_TAIGA)
                || biome.equals(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || biome.equals(Biomes.OLD_GROWTH_PINE_TAIGA);
    }
}
