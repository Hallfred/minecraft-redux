package com.haugen.redux.worldgen;

import static com.haugen.redux.worldgen.LandscapeNoise.*;

/** Shared pure landform targets. Terrain writes and climate depth must use the same calculation. */
final class LandscapeHeight {
    static int blendRadius(LandscapeFeature.Component component) {
        return switch (component) {
            case WETLAND_CHANNELS -> 48;
            case DUNES -> 32;
            case SULFUR_CRAGS -> 36;
            case TERRACES, ROLLING_LOWLANDS, MARBLE_CLIFFS, BASIN -> 12;
            default -> 0;
        };
    }

    static int target(LandscapeFeature.Config config, int x, int z, int height, int sea, LandscapeNoise noise, double edge) {
        double result = switch (config.component()) {
            case DUNES -> {
                double wave = 0.5 + 0.5 * Math.sin((x + noise.field(x, z, 220, 86) * 24) / 34 + z / 190.0);
                yield height + wave * wave * 12 * edge * smooth(62, 78, height);
            }
            case TERRACES -> {
                double spacing = 4 + noise.field(x, z, 140, 3) * 1.4;
                double phase = noise.field(x, z, 85, 4) * 3;
                double band = (height + phase) / spacing;
                double terrace = (Math.floor(band) + smooth(0.12, 0.90, band - Math.floor(band))) * spacing - phase;
                double weight = smooth(65, 76, height) * (1 - smooth(135, 170, height)) * edge;
                yield mix(height, terrace + noise.field(x, z, 26, 5), weight * 0.75);
            }
            case SULFUR_CRAGS -> {
                double ridge = smooth(-0.12, 0.62, noise.field(x, z, 85, 150));
                double relief = 30 * ridge * ridge + noise.field(x, z, 30, 151) * 5;
                double offset = noise.field(x, z, 125, 152) * 2.5;
                double band = (height + relief + offset) / 4.5;
                double shelf = (Math.floor(band) + smooth(0.44, 0.83, band - Math.floor(band))) * 4.5 - offset;
                yield mix(height, shelf, edge * smooth(sea + 1, sea + 16, height));
            }
            case ROLLING_LOWLANDS -> {
                double weight = smooth(65, 79, height) * (1 - smooth(92, 125, height)) * edge;
                yield mix(height, 72 + (height - 72) * 0.65 + noise.field(x, z, 62, 9) * 3.5, weight);
            }
            case WETLAND_CHANNELS -> {
                double plain = sea + 1.2 + noise.field(x, z, 128, 40) * 1.2 + noise.field(x, z, 35, 41) * 0.3;
                double channels = smooth(-0.25, 0.22, 0.12 - noise.field(x, z, 72, 42));
                // Keep cuts shallow and below upland aquifers, including in fixed-biome worlds.
                double weight = smooth(sea - 12, sea - 5, height) * (1 - smooth(sea + 4, sea + 16, height)) * edge;
                double channelFloor = clamp(plain - channels * config.depth(), height - 4, height + 3);
                yield mix(height, channelFloor, weight);
            }
            case MARBLE_CLIFFS -> {
                if (height < 60 || height >= 112) yield height;
                double lift = Math.max(0, 83 + noise.field(x, z, 74, 12) * 10 - height);
                yield height + (Math.min(3, lift) * smooth(0, 0.25, edge) + Math.max(0, lift - 3) * smooth(0.25, 1, edge))
                        * (1 - smooth(88, 112, height));
            }
            case BASIN -> {
                double weight = smooth(63, 75, height) * (1 - smooth(88, 130, height)) * edge;
                yield mix(height, height - (height - 64) * 0.35 + noise.field(x, z, 67, 18) * 3, weight);
            }
            default -> height;
        };
        return (int) Math.round(result);
    }

    private LandscapeHeight() {}
}
