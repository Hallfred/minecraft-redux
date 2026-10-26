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
        // Split a narrow climate interval rather than requiring a coarse vanilla cell's midpoint to land in it.
        if ((original.equals(Biomes.TAIGA) || original.equals(Biomes.FOREST)) && h < 0.1) {
            long low = Math.max(weirdness.min(), Climate.quantizeCoord(-0.72F));
            long high = Math.min(weirdness.max(), Climate.quantizeCoord(-0.64F));
            if (low < high) {
                for (float depth : new float[]{0, 1}) {
                    if (weirdness.min() < low) output.accept(Pair.of(Climate.parameters(temperature, humidity, continents, erosion,
                            Climate.Parameter.point(depth), new Climate.Parameter(weirdness.min(), low), offset), original));
                    output.accept(Pair.of(Climate.parameters(temperature, humidity, continents, erosion,
                            Climate.Parameter.point(depth), new Climate.Parameter(low, high), offset), ReduxBiomes.CHARRED_FOREST));
                    if (high < weirdness.max()) output.accept(Pair.of(Climate.parameters(temperature, humidity, continents, erosion,
                            Climate.Parameter.point(depth), new Climate.Parameter(high, weirdness.max()), offset), original));
                }
                return true;
            }
        }
        // Shore entries can span several temperature bands. Keep their colder part intact.
        if (w > 0 && original.equals(Biomes.STONY_SHORE)) {
            long boundary = Climate.quantizeCoord(-0.15F);
            if (temperature.min() < boundary && temperature.max() > boundary) {
                var warm = ReduxBiomes.MARBLE_CLIFFS;
                for (float depth : new float[]{0, 1}) {
                    output.accept(Pair.of(Climate.parameters(new Climate.Parameter(temperature.min(), boundary), humidity,
                            continents, erosion, Climate.Parameter.point(depth), weirdness, offset), original));
                    output.accept(Pair.of(Climate.parameters(new Climate.Parameter(boundary, temperature.max()), humidity,
                            continents, erosion, Climate.Parameter.point(depth), weirdness, offset), warm));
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
        if ((original.equals(Biomes.TAIGA) || original.equals(Biomes.FOREST)) && h < 0.1 && w >= -0.72 && w <= -0.64) return ReduxBiomes.CHARRED_FOREST;
        if ((original.equals(Biomes.BADLANDS) || original.equals(Biomes.ERODED_BADLANDS) || original.equals(Biomes.WOODED_BADLANDS)) && w < 0)
            return ReduxBiomes.PETRIFIED_BADLANDS;
        if (original.equals(Biomes.DESERT) && h < -0.1 && w > 0) return ReduxBiomes.SCORCHED_DUNES;
        if (original.equals(Biomes.STONY_SHORE) && t > -0.15 && w > 0) return ReduxBiomes.MARBLE_CLIFFS;
        if (original.equals(Biomes.MEADOW) && w < 0) return ReduxBiomes.ALPINE_MEADOWS;
        if ((original.equals(Biomes.JAGGED_PEAKS) || original.equals(Biomes.FROZEN_PEAKS) || original.equals(Biomes.STONY_PEAKS)) && w > 0)
            return ReduxBiomes.ALPINE_MASSIF;
        if ((original.equals(Biomes.SPARSE_JUNGLE) || original.equals(Biomes.JUNGLE)) && w > 0) return ReduxBiomes.TROPICAL_BASIN;
        if (original.equals(Biomes.BAMBOO_JUNGLE) && w > 0.4F) return ReduxBiomes.BAMBOO_WETLANDS;
        return original;
    }
}
