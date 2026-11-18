package com.haugen.redux.worldgen.continent;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Stored in noise settings, never in a process-global config that could change an existing world. */
public record ContinentSettings(int width, int length, int oceanGap, int climateScale, int humidityScale,
                                int exposedCaveSpacing, float exposedCaveChance, int exposedCaveRadius,
                                int surfaceBiomeSmoothing) {
    public ContinentSettings(int width, int length, int oceanGap, int climateScale, int humidityScale) {
        this(width, length, oceanGap, climateScale, humidityScale, 1536, 0.125F, 96, 40);
    }
    public static final ContinentSettings DEFAULT = new ContinentSettings(8000, 10000, 2000, 1800, 1500);
    public static final Codec<ContinentSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(4000, 20000).optionalFieldOf("width", 8000).forGetter(ContinentSettings::width),
            Codec.intRange(6000, 24000).optionalFieldOf("length", 10000).forGetter(ContinentSettings::length),
            Codec.intRange(1000, 6000).optionalFieldOf("ocean_gap", 2000).forGetter(ContinentSettings::oceanGap),
            Codec.intRange(500, 6000).optionalFieldOf("climate_scale", 1800).forGetter(ContinentSettings::climateScale),
            Codec.intRange(500, 6000).optionalFieldOf("humidity_scale", 1500).forGetter(ContinentSettings::humidityScale),
            Codec.intRange(512, 8192).optionalFieldOf("exposed_cave_spacing", 1536).forGetter(ContinentSettings::exposedCaveSpacing),
            Codec.floatRange(0, 1).optionalFieldOf("exposed_cave_chance", 0.125F).forGetter(ContinentSettings::exposedCaveChance),
            Codec.intRange(32, 192).optionalFieldOf("exposed_cave_radius", 96).forGetter(ContinentSettings::exposedCaveRadius),
            Codec.intRange(0, 96).optionalFieldOf("surface_biome_smoothing", 40).forGetter(ContinentSettings::surfaceBiomeSmoothing)
    ).apply(instance, ContinentSettings::new));

    // Multiples of a chunk keep structure search and continent ownership in agreement.
    public int spacingX() { return (width + oceanGap + 15) / 16 * 16; }
    public int spacingZ() { return (length + oceanGap + 15) / 16 * 16; }
}
