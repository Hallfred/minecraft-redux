package com.haugen.redux.client.atmosphere;

/** Smooth surface-fog distance changes; independent of the lightmap and brightness slider. */
public final class FogDistanceCurve {
    private FogDistanceCurve() { }

    public static float surfaceDistance(float timeOfDay, float rain, float dayDistance,
                                        float nightDistance, float rainDistance) {
        // Use the sun directly so weather does not also count as nighttime.
        float daylight = (float) Math.cos(timeOfDay * Math.PI * 2.0) * 2.0F + 0.2F;
        float night = 1.0F - Math.max(0.0F, Math.min(1.0F, daylight));
        night = night * night * (3.0F - 2.0F * night);
        float clearDistance = dayDistance + night * (nightDistance - dayDistance);
        float wetDistance = Math.min(clearDistance, rainDistance);
        return clearDistance + Math.max(0.0F, Math.min(1.0F, rain)) * (wetDistance - clearDistance);
    }
}
