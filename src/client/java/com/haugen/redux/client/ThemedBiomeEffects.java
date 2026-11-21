package com.haugen.redux.client;

import com.haugen.redux.content.biome.BiomeEnvironment;
import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class ThemedBiomeEffects {
    private static net.minecraft.client.multiplayer.ClientLevel mistLevel;
    private static float previousMist;
    private static float mist;
    private static float previousPaleMist;
    private static float paleMist;

    public static float tropicalMist(float partialTick) {
        return Mth.lerp(Mth.clamp(partialTick, 0, 1), previousMist, mist);
    }

    public static float paleGardenMist(float partialTick) {
        return Mth.lerp(Mth.clamp(partialTick, 0, 1), previousPaleMist, paleMist);
    }

    private static void updateMist(Minecraft client) {
        if (client.level != mistLevel) {
            mistLevel = client.level;
            previousMist = mist = 0;
            previousPaleMist = paleMist = 0;
        }
        if (client.level == null || client.getCameraEntity() == null || client.isPaused()) return;
        var camera = client.getCameraEntity();
        float total = 0, basin = 0, garden = 0;
        // Continuous weights avoid a new hard boundary when neighboring sample points cross biome edges.
        int step = 8;
        int centerX = Mth.floor(camera.getX() / step) * step;
        int centerZ = Mth.floor(camera.getZ() / step) * step;
        for (int x = centerX - 24; x <= centerX + 32; x += step) for (int z = centerZ - 24; z <= centerZ + 32; z += step) {
            double dx = x - camera.getX(), dz = z - camera.getZ();
            double weight = Math.max(0, 1 - (dx * dx + dz * dz) / (24 * 24));
            if (weight == 0) continue;
            BlockPos sample = BlockPos.containing(x, camera.getY(), z);
            total += (float)weight;
            if (!client.level.hasChunkAt(sample)) continue;
            var biome = client.level.getBiome(sample);
            if (biome.is(ReduxBiomes.TROPICAL_BASIN)) basin += (float)weight;
            if (biome.is(ReduxBiomes.PALE_GARDEN)) garden += (float)weight;
        }
        previousMist = mist;
        float target = total == 0 ? 0 : basin / total;
        mist += (target - mist) * 0.08F;
        if (mist < 0.0001F) mist = 0;
        previousPaleMist = paleMist;
        paleMist += ((total == 0 ? 0 : garden / total) - paleMist) * 0.12F;
        if (paleMist < 0.0001F) paleMist = 0;
    }
    public static void register() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ThemedBlocks.BLUE_GROTTO_FLOWER);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ThemedBlocks.YELLOW_SHRUB,
                ThemedBlocks.ORANGE_SHRUB, ThemedBlocks.STUNTED_RED_SHRUB);
        BlockRenderLayerMap.INSTANCE.putBlock(ThemedBlocks.FULGURITE, RenderType.translucent());
        ClientTickEvents.END_CLIENT_TICK.register(ThemedBiomeEffects::tick);
    }
    private static void tick(Minecraft client) {
        updateMist(client);
        if (client.level == null || client.player == null || client.isPaused()) return;
        var level = client.level;
        var pos = client.player.blockPosition();
        var biome = level.getBiome(pos);
        var random = level.random;
        int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        if (pos.getY() >= ground - 2 && pos.getY() <= ground + 3 && random.nextFloat() < mist * 0.5F) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + random.nextGaussian() * 10,
                    pos.getY() + random.nextDouble() * 2, pos.getZ() + random.nextGaussian() * 10, 0.005, 0.002, 0);
        }
    }
    private ThemedBiomeEffects() {}
}
