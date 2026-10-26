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
        if (w > 0 && (original.equals(Biomes.BEACH) || original.equals(Biomes.STONY_SHORE))) {
            float threshold = original.equals(Biomes.BEACH) ? 0.2F : -0.15F;
            long boundary = Climate.quantizeCoord(threshold);
            if (temperature.min() < boundary && temperature.max() > boundary) {
                var warm = original.equals(Biomes.BEACH) ? ReduxBiomes.BLOOMING_DUNES : ReduxBiomes.MARBLE_CLIFFS;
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
            if (w < 0) return ReduxBiomes.MARSH;
            if (t >= 0.2F) return ReduxBiomes.BAMBOO_WETLANDS;
        }
        if (original.equals(Biomes.MANGROVE_SWAMP)) return w < 0 ? ReduxBiomes.TROPICAL_BASIN : ReduxBiomes.BAMBOO_WETLANDS;
        if (original.equals(Biomes.FOREST) && t > 0.2 && h <= 0.1 && w > 0) return ReduxBiomes.CYPRESS_FIELDS;
        if ((original.equals(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || original.equals(Biomes.OLD_GROWTH_PINE_TAIGA)
                || original.equals(Biomes.DARK_FOREST)) && w < -0.75 && h > 0.1) return ReduxBiomes.ANCIENT_FOREST;
        if ((original.equals(Biomes.TAIGA) || original.equals(Biomes.FOREST)) && h < 0.1 && w >= -0.72 && w <= -0.64) return ReduxBiomes.CHARRED_FOREST;
        if ((original.equals(Biomes.BADLANDS) || original.equals(Biomes.ERODED_BADLANDS) || original.equals(Biomes.WOODED_BADLANDS)) && w < 0)
            return ReduxBiomes.PETRIFIED_BADLANDS;
        if (original.equals(Biomes.DESERT) && w < 0 && h > -0.35) return ReduxBiomes.BLOOMING_DUNES;
        if (original.equals(Biomes.DESERT) && h < -0.1 && w > 0) return ReduxBiomes.SCORCHED_DUNES;
        if (original.equals(Biomes.STONY_SHORE) && t > -0.15 && w > 0) return ReduxBiomes.MARBLE_CLIFFS;
        if (original.equals(Biomes.BEACH) && t > 0.2 && w > 0) return ReduxBiomes.BLOOMING_DUNES;
        if (original.equals(Biomes.MEADOW) && w < 0) return ReduxBiomes.ALPINE_MEADOWS;
        if ((original.equals(Biomes.JAGGED_PEAKS) || original.equals(Biomes.FROZEN_PEAKS) || original.equals(Biomes.STONY_PEAKS)) && w > 0)
            return ReduxBiomes.ALPINE_MASSIF;
        if ((original.equals(Biomes.SPARSE_JUNGLE) || original.equals(Biomes.JUNGLE)) && w > 0) return ReduxBiomes.TROPICAL_BASIN;
        if (original.equals(Biomes.BAMBOO_JUNGLE)) return ReduxBiomes.BAMBOO_WETLANDS;
        return original;
    }
}
