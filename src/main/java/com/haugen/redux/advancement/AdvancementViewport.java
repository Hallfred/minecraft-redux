package com.haugen.redux.advancement;

/** Scroll bounds for a tree whose nodes can extend in either direction from its root. */
public final class AdvancementViewport {
    private AdvancementViewport() {}

    public static double pan(double offset, double delta, int min, int max, int viewportSize) {
        if (max - min <= viewportSize) return (viewportSize - (double) min - max) / 2;
        return Math.clamp(offset + delta, viewportSize - (double) max, -(double) min);
    }
}
