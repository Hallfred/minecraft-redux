package com.haugen.redux.client.atmosphere;

/** Pure lightmap math; this changes presentation, never world light levels. */
public final class BetaLightCurve {
    private BetaLightCurve() { }

    /** Client daylight is about 1 at noon and 0.2 at midnight. */
    public static float skyDarken(float daylight) {
        float clamped = Math.max(0.0F, Math.min(1.0F, daylight));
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
}
