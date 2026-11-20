package com.haugen.redux.client.atmosphere;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;

/** Measures the water above the camera without loading chunks. */
public final class WaterClarity {
    private static final int MAX_DEPTH = 32;
    private static final int MAX_SURFACE_DEPTH = 24;
    private static final BlockPos.MutableBlockPos SAMPLE = new BlockPos.MutableBlockPos();
    private static ClientLevel lastLevel;
    private static long lastPosition;
    private static long lastTick;
    private static double lastSurface;

    public static float eyeDepth(ClientLevel level, Camera camera) {
        BlockPos position = camera.getBlockPosition();
        long key = position.asLong();
        long tick = level.getGameTime();
        if (level != lastLevel || key != lastPosition || tick != lastTick) {
            lastSurface = surfaceAbove(level, position);
            lastLevel = level;
            lastPosition = key;
            lastTick = tick;
        }
        return Math.max(0.0F, (float) (lastSurface - camera.getPosition().y));
    }

    private static double surfaceAbove(ClientLevel level, BlockPos position) {
        if (!level.hasChunk(position.getX() >> 4, position.getZ() >> 4)) return position.getY();
        SAMPLE.set(position);
        FluidState top = null;
        // Include the partial block containing the eye as well as the full depth above it.
        for (int depth = 0; depth <= MAX_DEPTH && !level.isOutsideBuildHeight(SAMPLE); depth++) {
            var fluid = level.getFluidState(SAMPLE);
            if (!fluid.is(FluidTags.WATER)) break;
            top = fluid;
            SAMPLE.setY(SAMPLE.getY() + 1);
        }
        if (top == null) return position.getY();
        SAMPLE.move(0, -1, 0);
        return SAMPLE.getY() + (double) top.getHeight(level, SAMPLE);
    }

    public static float deepFactor(float depth) {
        return depthFactor(depth, MAX_DEPTH);
    }

    private static float depthFactor(float depth, int maximum) {
        float t = Math.clamp((depth - 4) / (float) (maximum - 4), 0, 1);
        return t * t * (3 - 2 * t);
    }

    static byte surfaceDepth(ClientLevel level, int x, int surfaceY, int z) {
        // OCEAN_FLOOR is not sent to the client. Inspect the loaded chunk directly.
        var chunk = level.getChunk(x >> 4, z >> 4);
        int depth = 1;
        while (depth < MAX_SURFACE_DEPTH && surfaceY - depth >= level.getMinBuildHeight()
                && chunk.getFluidState(x, surfaceY - depth, z).is(FluidTags.WATER)) depth++;
        return (byte) Math.round(depthFactor(depth, MAX_SURFACE_DEPTH) * 4);
    }

    static void clear() { lastLevel = null; }

    private WaterClarity() {}
}
