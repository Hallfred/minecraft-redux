package com.haugen.redux;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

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
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void thermalPlacementOriginsStayInsideTheirChunk(GameTestHelper helper) {
        var level = helper.getLevel();
        // A clay floor and dripstone ceiling make all three placement pipelines
        // produce candidates, independently of rare natural cave geometry.
        var fixture = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getHeight") && args != null && args.length == 3) return 80;
                    if (method.getName().equals("getBlockState")) {
                        int y = ((BlockPos) args[0]).getY();
                        return (y <= 19 ? Blocks.CLAY : y == 30 ? Blocks.DRIPSTONE_BLOCK : Blocks.AIR).defaultBlockState();
                    }
                    try { return method.invoke(level, args); }
                    catch (java.lang.reflect.InvocationTargetException exception) { throw exception.getCause(); }
                });
        var registry = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (String name : List.of("dripstone", "dripleaf_clay", "lichen_clay")) {
            var id = MinecraftRedux.id("cave/thermal/" + name);
            var feature = registry.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, id));
            var context = new PlacementContext(fixture, level.getChunkSource().getGenerator(), Optional.of(feature));
            for (int seed = 0; seed < 16; seed++) {
                var random = RandomSource.create(seed);
                Stream<BlockPos> positions = Stream.of(BlockPos.ZERO);
                for (var modifier : feature.placement()) {
                    // Inspect exactly the candidates entering the failing biome check.
                    if (modifier.type() != PlacementModifierType.BIOME_FILTER)
                        positions = positions.flatMap(pos -> modifier.getPositions(context, random, pos));
                }
                var candidates = positions.map(BlockPos::immutable).toList();
                int maxX = candidates.stream().mapToInt(BlockPos::getX).max().orElse(-1);
                int maxZ = candidates.stream().mapToInt(BlockPos::getZ).max().orElse(-1);
                helper.assertTrue(!candidates.isEmpty(), "Fixture must exercise placement for " + id);
                helper.assertTrue(maxX < 16 && maxZ < 16, "Feature origins escaped their chunk: " + id + " max=" + maxX + "," + maxZ);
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
                var chunk = level.getChunk(x, z);
                helper.assertTrue(chunk.getNoiseBiome(x << 2, 0, z << 2).is(biome.unwrapKey().orElseThrow()),
                        "Real generation must finish for thermal cave chunk " + x + ", " + z);
            }
        }
        helper.succeed();
    }
}
