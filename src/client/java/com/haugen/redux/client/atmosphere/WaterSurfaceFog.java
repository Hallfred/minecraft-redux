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
    private record Strip(int x, int z, int length, float y, int waterColor) {}
    private final List<Strip> strips = new ArrayList<>();
    private ClientLevel level;
    private int centerX, centerZ;
    private long sampledAt;

    void render(WorldRenderContext context) {
        if (level != null && level != context.world()) clear();
        var config = AtmosphereConfig.INSTANCE;
        var camera = context.camera();
        if (!config.waterSurfaceFog || config.waterSurfaceStrength == 0 || camera.getFluidInCamera() != FogType.NONE
                || !context.world().dimension().equals(Level.OVERWORLD)) return;
        if (camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return;
        var eye = camera.getPosition();
        int x = Mth.floor(eye.x) & ~7, z = Mth.floor(eye.z) & ~7;
        if (level != context.world() || x != centerX || z != centerZ || context.world().getGameTime() - sampledAt >= 10) {
            level = context.world();
            centerX = x;
            centerZ = z;
            sampledAt = level.getGameTime();
            sample();
        }
        if (strips.isEmpty()) return;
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
            for (var strip : strips) {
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

    private void sample() {
        strips.clear();
        var pos = new BlockPos.MutableBlockPos();
        // Cover the whole eight-block camera cell so the circular fade finishes before the cache edge.
        for (int z = centerZ - RADIUS; z < centerZ + RADIUS + 8; z++) {
            for (int x = centerX - RADIUS; x < centerX + RADIUS + 8; x++) {
                pos.set(x, 0, z);
                if (!level.hasChunkAt(pos)) continue;
                pos.setY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
                if (!level.getBlockState(pos).is(Blocks.WATER)) continue;
                var fluid = level.getFluidState(pos);
                if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) continue;
                float y = pos.getY() + fluid.getHeight(level, pos) + 0.002F;
                int color = level.getBiome(pos).value().getWaterColor();
                int last = strips.size() - 1;
                if (last >= 0) {
                    var previous = strips.get(last);
                    if (previous.z == z && previous.x + previous.length == x && previous.length < 8
                            && previous.y == y && previous.waterColor == color) {
                        strips.set(last, new Strip(previous.x, z, previous.length + 1, y, color));
                        continue;
                    }
                }
                strips.add(new Strip(x, z, 1, y, color));
            }
        }
    }

    void clear() {
        strips.clear();
        level = null;
    }
}
