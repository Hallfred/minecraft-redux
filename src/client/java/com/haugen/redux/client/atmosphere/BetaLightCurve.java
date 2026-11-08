package com.haugen.redux.client.atmosphere;

/** Pure lightmap math; this changes presentation, never world light levels. */
public final class BetaLightCurve {
    private BetaLightCurve() { }

    /** Client daylight is about 1 at noon and 0.2 at midnight. */
    public static float skyDarken(float daylight) {
        float clamped = Math.clamp(daylight, 0.0F, 1.0F);
        // Keep fractional levels so dusk and dawn do not jump between whole light levels.
        return (1.0F - clamped) * 15.0F;
    }

    public static float brightness(int block, int sky, float skyDarken, float floor, float gamma) {
        float level = Math.max(block, Math.max(0, sky - skyDarken)) / 15.0F;
        float curved = level / (4.0F - 3.0F * level);
        float value = floor + (1.0F - floor) * curved;
        float inverse = 1.0F - value;
        float lifted = 1.0F - inverse * inverse * inverse * inverse;
        return value + gamma * (lifted - value);
    }

    /** Warm block light and cool shade, interpolated by the renderer's existing vertex light values. */
    public static int lightmapColor(int block, int sky, float skyDarken, float floor, float gamma, float strength) {
        float value = brightness(block, sky, skyDarken, floor, gamma);
        float sunlight = Math.max(0, sky - skyDarken);
        float warm = strength * block * block / (block * block + sunlight * sunlight + 1);
        float cool = strength * (1 - sunlight / 15) * (1 - block / 15.0F);
        int red = Math.round(255 * value * (1 - cool * 0.28F));
        int green = Math.round(255 * value * (1 - warm * 0.22F - cool * 0.10F));
        int blue = Math.round(255 * value * (1 - warm * 0.48F));
        // NativeImage stores ABGR, with red in the low byte.
        return 0xFF000000 | blue << 16 | green << 8 | red;
    }
}
