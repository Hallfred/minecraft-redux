package com.haugen.redux;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Exercises feature placement against real chunk-status dependency boundaries. */
public class WorldgenBoundaryGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "noise_world_loading", timeoutTicks = 1200)
    public void noiseWorldCreatesReopensAndGeneratesNewChunks(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        var storageField = Arrays.stream(MinecraftServer.class.getDeclaredFields())
                .filter(field -> field.getType() == LevelStorageSource.LevelStorageAccess.class).findFirst().orElseThrow();
        storageField.setAccessible(true);
        var storage = (LevelStorageSource.LevelStorageAccess) storageField.get(server);
        var key = ResourceKey.create(Registries.DIMENSION, MinecraftRedux.id("world_loading_regression_" + UUID.randomUUID()));
        var preset = server.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL).value();
        var progress = new ChunkProgressListener() {
            public void updateSpawnPos(ChunkPos pos) {}
            public void onStatusChange(ChunkPos pos, ChunkStatus status) {}
            public void start() {}
            public void stop() {}
        };
        BlockPos marker = new BlockPos(1, 300, 1);
        for (int load = 0; load < 2; load++) {
            var generator = preset.createWorldDimensions().overworld();
            var stem = new LevelStem(helper.getLevel().dimensionTypeRegistration(), generator);
            try (var level = new ServerLevel(server, Util.backgroundExecutor(), storage,
                    new DerivedLevelData(server.getWorldData(), (ServerLevelData) helper.getLevel().getLevelData()),
                    key, stem, progress, false, 1234L, List.of(), false, null)) {
                level.getChunk(0, 0);
                if (load == 0) level.setBlock(marker, Blocks.DIAMOND_BLOCK.defaultBlockState(), 2);
                else {
                    helper.assertTrue(level.getBlockState(marker).is(Blocks.DIAMOND_BLOCK), "Existing noise chunks must load from disk");
                    var chunk = level.getChunk(1, 0);
                    helper.assertTrue(chunk.getBlockState(new BlockPos(16, -64, 0)).is(Blocks.BEDROCK),
                            "A reopened world must finish generating neighboring noise chunks");
                }
                level.save(null, true, false);
                finishLevelTasks(server);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "thermal_chunk_generation", timeoutTicks = 1200)
    public void thermalCavesGenerateAcrossChunkEdges(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        var storageField = Arrays.stream(MinecraftServer.class.getDeclaredFields())
                .filter(field -> field.getType() == LevelStorageSource.LevelStorageAccess.class).findFirst().orElseThrow();
        storageField.setAccessible(true);
        var storage = (LevelStorageSource.LevelStorageAccess) storageField.get(server);
        var biome = server.registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(ResourceKey.create(Registries.BIOME, MinecraftRedux.id("cave/thermal_caves")));
        var settings = server.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator = new NoiseBasedChunkGenerator(new FixedBiomeSource(biome), settings);
        var stem = new LevelStem(helper.getLevel().dimensionTypeRegistration(), generator);
        var key = ResourceKey.create(Registries.DIMENSION,
                MinecraftRedux.id("thermal_regression_" + UUID.randomUUID()));
        var progress = new ChunkProgressListener() {
            public void updateSpawnPos(ChunkPos pos) {}
            public void onStatusChange(ChunkPos pos, ChunkStatus status) {}
            public void start() {}
            public void stop() {}
        };
        try (var level = new ServerLevel(server, Util.backgroundExecutor(), storage,
                new DerivedLevelData(server.getWorldData(), (ServerLevelData) helper.getLevel().getLevelData()),
                key, stem, progress, false, 1234L, List.of(), false, null)) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                // The regression was a placement failure across dependency boundaries.
                // Completing real decoration, rather than inspecting modifier lists, is the check.
                level.getChunk(x, z);
            }
            finishLevelTasks(server);
        }
        helper.succeed();
    }

    private static void finishLevelTasks(MinecraftServer server) {
        // Block placement can queue POI updates on the server. Run them while the temporary
        // level's storage worker can still service reads.
        var drained = new java.util.concurrent.atomic.AtomicBoolean();
        server.tell(new TickTask(server.getTickCount(), () -> drained.set(true)));
        server.managedBlock(drained::get);
    }
}
