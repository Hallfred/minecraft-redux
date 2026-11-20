package com.haugen.redux.client.atmosphere;

/** Smooth surface-fog distance changes; independent of the lightmap and brightness slider. */
public final class FogDistanceCurve {
    private FogDistanceCurve() { }

    public static float waterlineBlend(float eyeDepth) {
        float t = Math.clamp(eyeDepth / 3.5F, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    public static float surfaceEnd(float renderDistance, float cap) {
        return Math.min(cap, renderDistance - Math.min(8.0F, renderDistance * 0.08F));
    }

    public static float surfaceDistance(float timeOfDay, float rain, float dayDistance,
                                        float nightDistance, float rainDistance) {
        // Use the sun directly so weather does not also count as nighttime.
        float daylight = (float) Math.cos(timeOfDay * Math.PI * 2.0) * 2.0F + 0.2F;
        float night = 1.0F - Math.clamp(daylight, 0.0F, 1.0F);
        night = night * night * (3.0F - 2.0F * night);
        float clearDistance = dayDistance + night * (nightDistance - dayDistance);
        float wetDistance = Math.min(clearDistance, rainDistance);
        return clearDistance + Math.clamp(rain, 0.0F, 1.0F) * (wetDistance - clearDistance);
    }
}
