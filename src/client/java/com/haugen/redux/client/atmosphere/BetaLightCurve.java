package com.haugen.redux.client.atmosphere;

/** Pure lightmap math; this changes presentation, never world light levels. */
public final class BetaLightCurve {
    private BetaLightCurve() { }

    /** Client daylight is about 1 at noon and 0.2 at midnight. */
    public static float skyDarken(float daylight) {
        return (1.0F - Math.clamp(daylight, 0.0F, 1.0F)) * 15.0F;
    }

    private static float falloff(float level, float contrast) {
        return level / (contrast - (contrast - 1.0F) * level);
    }

    private static float smooth(float value) {
        float t = Math.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float gammaLift(float value, float gamma) {
        float inverse = 1.0F - value;
        return value + gamma * (1.0F - inverse * inverse * inverse * inverse - value);
    }

    /** Mixes daylight and block light while keeping the unlit floor independent of gamma. */
    public static int lightmapColor(int block, int sky, float skyDarken, float floor, float gamma, float strength, boolean reference) {
        float skyLevel = Math.max(0, sky - skyDarken) / 15.0F;
        if (reference) return referenceColor(block, skyLevel, floor, gamma, strength);

        float artificial = falloff(block / 15.0F, 3.6F);
        float ambient = falloff(skyLevel, 4.35F);
        float dominant = Math.max(artificial, ambient);
        float fill = Math.min(artificial, ambient) * (1.0F - dominant) * 0.22F;
        float light = dominant + fill;
        float value = floor + (1.0F - floor) * light;
        // Gamma helps read partially lit surfaces without lifting fully unlit blocks.
        value = gammaLift(value, gamma * smooth(light / 0.22F));

        float tint = strength * smooth(light / 0.12F) / Math.max(0.0001F, artificial + ambient);
        float warm = tint * artificial;
        float skyTint = tint * ambient;
        float daylight = smooth((skyLevel - 0.22F) / 0.70F);
        float cool = skyTint * (1.0F - daylight);
        float cream = skyTint * daylight;

        return pack(value * (1.0F + 0.04F * warm - 0.33F * cool + 0.06F * cream),
                    value * (1.0F - 0.26F * warm + 0.01F * cream),
                    value * (1.0F - 0.69F * warm + 0.31F * cool - 0.10F * cream));
    }

    private static int referenceColor(int block, float skyLevel, float floor, float gamma, float strength) {
        float value = gammaLift(floor + (1.0F - floor) * falloff(Math.max(block / 15.0F, skyLevel), 4.0F), gamma);
        float sunlight = skyLevel * 15.0F;
        float warm = strength * block * block / (block * block + sunlight * sunlight + 1);
        float cool = strength * (1 - skyLevel) * (1 - block / 15.0F);
        return pack(value * (1.0F - 0.28F * cool),
                    value * (1.0F - 0.22F * warm - 0.10F * cool),
                    value * (1.0F - 0.48F * warm));
    }

    private static int pack(float red, float green, float blue) {
        // NativeImage stores ABGR, with red in the low byte.
        return 0xFF000000 | channel(blue) << 16 | channel(green) << 8 | channel(red);
    }

    private static int channel(float value) {
        return Math.round(255.0F * Math.clamp(value, 0.0F, 1.0F));
    }
}
