package com.haugen.redux.client.atmosphere;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

/** A thin, depth-tested tint on visible water. Camera motion changes opacity, never chunk meshes. */
final class WaterSurfaceFog {
    private static final int RADIUS = 48;
    private static final int CELL = 8;
    private static final int SIDE = RADIUS * 2 + CELL;
    private static final int BIOME_MARGIN = 2;
    private static final int CHUNK_GRID = 8; // The footprint plus the biome margin fits in 64 chunk bits.
    private record Strip(int x, int z, int length, float y, int waterColor) {}
    private final List<Strip> strips = new ArrayList<>();
    private final float[] heights = new float[SIDE * SIDE];
    private final int[] colors = new int[SIDE * SIDE];
    private final boolean[] valid = new boolean[SIDE * SIDE];
    private final BlockPos.MutableBlockPos samplePos = new BlockPos.MutableBlockPos();
    private ClientLevel level;
    private int centerX, centerZ;
    private long sampledAt;
    private long refreshedAt;
    private long loadedChunks;

    void render(WorldRenderContext context) {
        if (level != null && level != context.world()) clear();
        var config = AtmosphereConfig.INSTANCE;
        var camera = context.camera();
        if (!config.waterSurfaceFog || config.waterSurfaceStrength == 0 || camera.getFluidInCamera() != FogType.NONE
                || !context.world().dimension().equals(Level.OVERWORLD)) return;
        if (camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return;
        var eye = camera.getPosition();
        int x = Mth.floor(eye.x) & -CELL, z = Mth.floor(eye.z) & -CELL;
        long now = context.world().getGameTime();
        long age = now - sampledAt;
        if (level != context.world() || x != centerX || z != centerZ || age < 0 || age >= 10) {
            long refreshAge = now - refreshedAt;
            boolean reuse = level == context.world() && age >= 0 && age < 10 && refreshAge >= 0 && refreshAge < 10;
            level = context.world();
            sample(x, z, reuse);
            centerX = x;
            centerZ = z;
            sampledAt = now;
            if (!reuse) refreshedAt = now;
        }
        int first = 0;
        while (first < strips.size() && eye.y <= strips.get(first).y) first++;
        if (first == strips.size()) return;
        float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(true);
        Vec3 sky = level.getSkyColor(eye, partialTick);
        float daylight = Math.max(0.12F, level.getSkyDarken(partialTick));
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int index = first; index < strips.size(); index++) {
                var strip = strips.get(index);
                if (eye.y <= strip.y) continue;
                float red = (float)sky.x * 0.65F + ((strip.waterColor >> 16 & 255) / 255.0F) * daylight * 0.35F;
                float green = (float)sky.y * 0.65F + ((strip.waterColor >> 8 & 255) / 255.0F) * daylight * 0.35F;
                float blue = (float)sky.z * 0.65F + ((strip.waterColor & 255) / 255.0F) * daylight * 0.35F;
                vertex(buffer, eye, strip.x, strip.y, strip.z, red, green, blue, config.waterSurfaceStrength);
                vertex(buffer, eye, strip.x + strip.length, strip.y, strip.z, red, green, blue, config.waterSurfaceStrength);
                vertex(buffer, eye, strip.x + strip.length, strip.y, strip.z + 1, red, green, blue, config.waterSurfaceStrength);
                vertex(buffer, eye, strip.x, strip.y, strip.z + 1, red, green, blue, config.waterSurfaceStrength);
            }
            var mesh = buffer.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static void vertex(BufferBuilder buffer, Vec3 eye, double x, double y, double z,
                               float red, float green, float blue, float strength) {
        float dx = (float)(x - eye.x), dy = (float)(y - eye.y), dz = (float)(z - eye.z);
        float distance = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        float grazing = 1 - Math.abs(dy) / Math.max(0.001F, distance);
        float fresnel = 0.02F + 0.98F * grazing * grazing * grazing * grazing * grazing;
        float fade = Mth.clamp((RADIUS - distance) / 12, 0, 1);
        fade = fade * fade * (3 - 2 * fade);
        buffer.addVertex(dx, dy, dz).setColor(red, green, blue, strength * fresnel * fade);
    }

    private void sample(int centerX, int centerZ, boolean reuse) {
        strips.clear();
        int minX = centerX - RADIUS;
        int minZ = centerZ - RADIUS;
        int previousMinX = this.centerX - RADIUS;
        int previousMinZ = this.centerZ - RADIUS;
        long nextLoadedChunks = loadedChunks(minX, minZ);
        int firstChunkX = (minX - BIOME_MARGIN) >> 4;
        int firstChunkZ = (minZ - BIOME_MARGIN) >> 4;
        if (reuse) {
            long changed = loadedChunks ^ loadedChunks(previousMinX, previousMinZ);
            int chunkX = (previousMinX - BIOME_MARGIN) >> 4;
            int chunkZ = (previousMinZ - BIOME_MARGIN) >> 4;
            while (changed != 0) {
                int bit = Long.numberOfTrailingZeros(changed);
                invalidateChunk(level, chunkX + bit % CHUNK_GRID, chunkZ + bit / CHUNK_GRID);
                changed &= changed - 1;
            }
        }
        // Cover the whole eight-block camera cell so the circular fade finishes before the cache edge.
        for (int z = minZ; z < minZ + SIDE; z++) {
            boolean reuseRow = reuse && z >= previousMinZ && z < previousMinZ + SIDE;
            int row = Math.floorMod(z, SIDE) * SIDE;
            long loadedRow = nextLoadedChunks >>> (((z >> 4) - firstChunkZ) * CHUNK_GRID);
            int length = 0;
            float runHeight = 0;
            int runColor = 0;
            for (int x = minX; x < minX + SIDE; x++) {
                int index = row + Math.floorMod(x, SIDE);
                if (!reuseRow || x < previousMinX || x >= previousMinX + SIDE || !valid[index]) {
                    boolean loaded = (loadedRow & (1L << ((x >> 4) - firstChunkX))) != 0;
                    sampleColumn(x, z, index, loaded);
                }
                float height = heights[index];
                int color = colors[index];
                if (length > 0 && (length == CELL || height != runHeight || color != runColor)) {
                    strips.add(new Strip(x - length, z, length, runHeight, runColor));
                    length = 0;
                }
                if (Float.isNaN(height)) continue;
                runHeight = height;
                runColor = color;
                length++;
            }
            if (length > 0) strips.add(new Strip(minX + SIDE - length, z, length, runHeight, runColor));
        }
        loadedChunks = nextLoadedChunks;
    }

    private long loadedChunks(int minX, int minZ) {
        int firstX = (minX - BIOME_MARGIN) >> 4;
        int firstZ = (minZ - BIOME_MARGIN) >> 4;
        int lastX = (minX + SIDE - 1 + BIOME_MARGIN) >> 4;
        int lastZ = (minZ + SIDE - 1 + BIOME_MARGIN) >> 4;
        long loaded = 0;
        for (int z = firstZ; z <= lastZ; z++) {
            for (int x = firstX; x <= lastX; x++) {
                if (level.hasChunk(x, z)) loaded |= 1L << ((z - firstZ) * CHUNK_GRID + x - firstX);
            }
        }
        return loaded;
    }

    private void sampleColumn(int x, int z, int index, boolean loaded) {
        valid[index] = true;
        heights[index] = Float.NaN;
        if (!loaded) return;
        var pos = samplePos.set(x, 0, z);
        pos.setY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
        var state = level.getBlockState(pos);
        if (!state.is(Blocks.WATER)) return;
        var fluid = state.getFluidState();
        if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) return;
        heights[index] = pos.getY() + fluid.getHeight(level, pos) + 0.002F;
        colors[index] = level.getBiome(pos).value().getWaterColor();
    }

    void invalidateColumn(ClientLevel world, int x, int z) {
        if (level != world || x < centerX - RADIUS || x >= centerX - RADIUS + SIDE
                || z < centerZ - RADIUS || z >= centerZ - RADIUS + SIDE) return;
        valid[Math.floorMod(z, SIDE) * SIDE + Math.floorMod(x, SIDE)] = false;
    }

    void invalidateChunk(ClientLevel world, int chunkX, int chunkZ) {
        if (level != world) return;
        // Biome zoom can select the adjacent chunk within two blocks of a border.
        int minX = Math.max(centerX - RADIUS, (chunkX << 4) - BIOME_MARGIN);
        int endX = Math.min(centerX - RADIUS + SIDE, (chunkX << 4) + 16 + BIOME_MARGIN);
        int minZ = Math.max(centerZ - RADIUS, (chunkZ << 4) - BIOME_MARGIN);
        int endZ = Math.min(centerZ - RADIUS + SIDE, (chunkZ << 4) + 16 + BIOME_MARGIN);
        for (int z = minZ; z < endZ; z++) {
            int row = Math.floorMod(z, SIDE) * SIDE;
            for (int x = minX; x < endX; x++) valid[row + Math.floorMod(x, SIDE)] = false;
        }
    }

    void clear() {
        strips.clear();
        level = null;
    }
}
