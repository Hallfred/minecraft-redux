package com.haugen.redux.client;

import com.haugen.redux.content.biome.BiomeEnvironment;
import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;

public final class ThemedBiomeEffects {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0.85F, 0.72F, 0.44F), 0.6F);
    private static final DustParticleOptions MIRAGE = new DustParticleOptions(new Vector3f(0.2F, 0.75F, 0.9F), 3.0F);
    private static net.minecraft.client.multiplayer.ClientLevel mistLevel;
    private static float previousMist;
    private static float mist;

    public static float tropicalMist(float partialTick) {
        return net.minecraft.util.Mth.lerp(net.minecraft.util.Mth.clamp(partialTick, 0, 1), previousMist, mist);
    }

    private static void updateMist(Minecraft client) {
        if (client.level != mistLevel) {
            mistLevel = client.level;
            previousMist = mist = 0;
        }
        if (client.level == null || client.getCameraEntity() == null || client.isPaused()) return;
        var camera = client.getCameraEntity();
        float total = 0, basin = 0;
        // Continuous weights avoid a new hard boundary when neighboring sample points cross biome edges.
        int step = 8;
        int centerX = net.minecraft.util.Mth.floor(camera.getX() / step) * step;
        int centerZ = net.minecraft.util.Mth.floor(camera.getZ() / step) * step;
        for (int x = centerX - 24; x <= centerX + 32; x += step) for (int z = centerZ - 24; z <= centerZ + 32; z += step) {
            double dx = x - camera.getX(), dz = z - camera.getZ();
            double weight = Math.max(0, 1 - (dx * dx + dz * dz) / (24 * 24));
            if (weight == 0) continue;
            BlockPos sample = BlockPos.containing(x, camera.getY(), z);
            total += (float)weight;
            if (client.level.hasChunkAt(sample) && client.level.getBiome(sample).is(ReduxBiomes.TROPICAL_BASIN)) basin += (float)weight;
        }
        previousMist = mist;
        float target = total == 0 ? 0 : basin / total;
        mist += (target - mist) * 0.08F;
        if (mist < 0.0001F) mist = 0;
    }
    public static void register() {
        EntityRendererRegistry.register(BiomeEnvironment.TUMBLEWEED, ItemEntityRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ThemedBlocks.MEGA_FERN, ThemedBlocks.BLUE_GROTTO_FLOWER, ThemedBlocks.SILVER_FIR_SAPLING);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutoutMipped(), ThemedBlocks.SILVER_FIR_LEAVES, ThemedBlocks.ANCIENT_LEAVES, ThemedBlocks.MARBLE_GRASS);
        BlockRenderLayerMap.INSTANCE.putBlock(ThemedBlocks.FULGURITE, RenderType.translucent());
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, level, pos, tint) ->
                level != null && pos != null ? net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(level, pos) : net.minecraft.world.level.GrassColor.getDefaultColor(), ThemedBlocks.MARBLE_GRASS);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register((stack, tint) -> net.minecraft.world.level.GrassColor.getDefaultColor(), ThemedBlocks.MARBLE_GRASS.asItem());
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, level, pos, tint) ->
                level != null && pos != null ? net.minecraft.client.renderer.BiomeColors.getAverageFoliageColor(level, pos)
                        : net.minecraft.world.level.FoliageColor.getDefaultColor(), ThemedBlocks.ANCIENT_LEAVES);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register((stack, tint) ->
                net.minecraft.world.level.FoliageColor.getDefaultColor(), ThemedBlocks.ANCIENT_LEAVES.asItem());
        ClientTickEvents.END_CLIENT_TICK.register(ThemedBiomeEffects::tick);
    }
    private static void tick(Minecraft client) {
        updateMist(client);
        if (client.level == null || client.player == null || client.isPaused()) return;
        var level = client.level;
        var pos = client.player.blockPosition();
        var biome = level.getBiome(pos);
        var random = level.random;
        if (BiomeEnvironment.goldenHaze(level, biome) && random.nextInt(2) == 0) {
            level.addParticle(GOLD, pos.getX() + random.nextGaussian() * 15,
                    pos.getY() + random.nextDouble() * 7, pos.getZ() + random.nextGaussian() * 15, 0.08, 0, 0.03);
        }
        int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        if (pos.getY() >= ground - 2 && pos.getY() <= ground + 3 && random.nextFloat() < mist * 0.5F) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + random.nextGaussian() * 10,
                    pos.getY() + random.nextDouble() * 2, pos.getZ() + random.nextGaussian() * 10, 0.005, 0.002, 0);
        }
        long time = Math.floorMod(level.getDayTime(), 24000);
        if (biome.is(ReduxBiomes.BLOOMING_DUNES) && time >= 5000 && time <= 7000 && level.canSeeSky(pos)) {
            // Stable distant anchors; no mirage particles are emitted once the observer gets close.
            int cellX = Math.floorDiv(pos.getX(), 128) * 128 + 64;
            int cellZ = Math.floorDiv(pos.getZ(), 128) * 128 + 64;
            double distance = Math.hypot(cellX - pos.getX(), cellZ - pos.getZ());
            if (distance > 32 && distance < 100) {
                BlockPos anchor = new BlockPos(cellX, pos.getY(), cellZ);
                if (!level.hasChunkAt(anchor)) return;
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cellX, cellZ) + 1;
                // Ordinary particles are culled beyond 32 blocks, exactly where this mirage must appear.
                for (int i = 0; i < 10; i++) level.addAlwaysVisibleParticle(MIRAGE, true, cellX + random.nextDouble() * 14 - 7,
                        y + random.nextDouble() * 0.6, cellZ + random.nextDouble() * 8 - 4, 0, 0, 0);
            }
        }
    }
    private ThemedBiomeEffects() {}
}
