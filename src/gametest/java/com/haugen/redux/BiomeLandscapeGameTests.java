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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;

import java.util.List;
import java.util.UUID;

public class BiomeLandscapeGameTests implements FabricGameTest {
    private static final long SCREENSHOT_SEED = -1845339229783804515L;

    @GameTest(template = EMPTY_STRUCTURE)
    public void legacyTreesUseJungleWoodAndNativePalmsKeepPalmWood(GameTestHelper helper) {
        var configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (String name : List.of("coastal/jungle_tree", "jungle/vanilla/bending_jungle_tree", "jungle/mega/giant_tree/trunk", "canyon/sandstone/palm_medium")) {
            var tree = (net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) configured.get(MinecraftRedux.id(name)).config();
            helper.assertTrue(tree.trunkProvider.getState(net.minecraft.util.RandomSource.create(1), BlockPos.ZERO).is(Blocks.JUNGLE_LOG),
                    "Legacy jungle tree still uses substituted wood: " + name);
        }
        var palm = (net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration) configured.get(MinecraftRedux.id("palm_original")).config();
        helper.assertTrue(palm.trunkProvider.getState(net.minecraft.util.RandomSource.create(1), BlockPos.ZERO).is(com.haugen.redux.registry.ReduxBlocks.PALM_LOG),
                "Native Redux palms must keep their own wood");
        helper.assertTrue(com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(
                Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState()).is(Blocks.JUNGLE_LOG), "Jungle structure wood must not turn back into palm");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "landscape_borders", timeoutTicks = 1200)
    public void photographedContinentalBiomeBordersKeepSupportedVegetation(GameTestHelper helper) throws Exception {
        var generator = helper.getLevel().registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        try (var world = world(helper, generator, SCREENSHOT_SEED)) {
            var climate = world.getChunkSource().randomState().sampler().sample(1016 >> 2, 120 >> 2, 3312 >> 2);
            MinecraftRedux.LOGGER.info("Screenshot climate: T={} C={}", net.minecraft.world.level.biome.Climate.unquantizeCoord(climate.temperature()),
                    net.minecraft.world.level.biome.Climate.unquantizeCoord(climate.continentalness()));
            int unsupported = 0, largestStep = 0, introducedStep = 0, surfaceCuts = 0;
            BlockPos worst = BlockPos.ZERO, neighbor = BlockPos.ZERO;
            for (var center : List.of(new ChunkPos(63, 207), new ChunkPos(85, 239), new ChunkPos(91, 267))) {
                // Compare the landform stage before carvers can legitimately expose cave mouths or ravines.
                var surfaces = new java.util.HashMap<Long, Integer>();
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                    var chunk = world.getChunkSource().getChunk(center.x + dx, center.z + dz, ChunkStatus.SURFACE, true);
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) surfaces.put(
                            ChunkPos.asLong(chunk.getPos().getMinBlockX() + x, chunk.getPos().getMinBlockZ() + z),
                            chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) + 1);
                }
                for (int x = center.getMinBlockX() - 32; x <= center.getMaxBlockX() + 32; x++)
                    for (int z = center.getMinBlockZ() - 32; z <= center.getMaxBlockZ() + 32; z++) {
                        int floor = surfaces.get(ChunkPos.asLong(x, z));
                        int before = Integer.MIN_VALUE;
                        if ((x & 7) == 0 && (z & 7) == 0) {
                            before = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, world, world.getChunkSource().randomState());
                            if (before - floor > 12) surfaceCuts++;
                        }
                        for (var side : List.of(new BlockPos(x + 1, 0, z), new BlockPos(x, 0, z + 1))) {
                            int difference = Math.abs(floor - surfaces.get(ChunkPos.asLong(side.getX(), side.getZ())));
                            if (difference <= 8) continue;
                            if (before == Integer.MIN_VALUE) before = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, world, world.getChunkSource().randomState());
                            int beside = generator.getBaseHeight(side.getX(), side.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, world, world.getChunkSource().randomState());
                            int added = difference - Math.abs(before - beside);
                            if (added > introducedStep) { introducedStep = added; worst = new BlockPos(x, floor, z); neighbor = side; }
                        }
                    }
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) world.getChunk(center.x + dx, center.z + dz);
                for (int x = center.getMinBlockX() - 32; x <= center.getMaxBlockX() + 32; x++)
                    for (int z = center.getMinBlockZ() - 32; z <= center.getMaxBlockZ() + 32; z++) {
                        int floor = ground(world, x, z);
                        for (var side : List.of(new BlockPos(x + 1, 0, z), new BlockPos(x, 0, z + 1))) {
                            int difference = Math.abs(floor - ground(world, side.getX(), side.getZ()));
                            if (difference > largestStep) { largestStep = difference; worst = new BlockPos(x, floor, z); neighbor = side; }
                        }
                        for (int y = floor + 1; y < 240; y++) {
                            var pos = new BlockPos(x, y, z);
                            var state = world.getBlockState(pos);
                            if (state.is(Blocks.BAMBOO) && !state.canSurvive(world, pos)) unsupported++;
                        }
                    }
            }
            MinecraftRedux.LOGGER.info("Screenshot seed regression: {} unsupported bamboo blocks, largest step {}, added step {}", unsupported, largestStep, introducedStep);
            for (var point : List.of(worst, neighbor)) {
                int original = generator.getBaseHeight(point.getX(), point.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, world, world.getChunkSource().randomState());
                var rawBiome = generator.getBiomeSource().getNoiseBiome(point.getX() >> 2, original >> 2, point.getZ() >> 2, world.getChunkSource().randomState().sampler());
                MinecraftRedux.LOGGER.info("Worst border at {}: original={}, ground={}, original biome={}", point, original,
                        ground(world, point.getX(), point.getZ()), rawBiome.unwrapKey());
            }
            helper.assertTrue(unsupported == 0, "Terrain cuts left unsupported bamboo at the photographed biome borders: " + unsupported);
            helper.assertTrue(surfaceCuts > 4, "Landforms must finish before neighboring chunks decorate: " + surfaceCuts);
            helper.assertTrue(introducedStep <= 8, "Biome terrain added a vertical border wall: " + introducedStep);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "landscape_surfaces", timeoutTicks = 1200)
    public void canyonBiomesHaveTheirFoundationalSurfaceMaterials(GameTestHelper helper) throws Exception {
        var registries = helper.getLevel().registryAccess();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, MinecraftRedux.id("continents_overworld")));
        for (String name : List.of("glacial_chasm", "frozen_cliffs", "sandstone_valley", "ancient_sands", "painted_mountains")) {
            var biome = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, MinecraftRedux.id(name)));
            var generator = new NoiseBasedChunkGenerator(new FixedBiomeSource(biome), settings);
            try (var world = world(helper, generator, SCREENSHOT_SEED)) {
                int themed = 0;
                for (int cx = 0; cx < 2; cx++) {
                    var chunk = world.getChunk(cx, 0);
                    for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++) for (int z = 0; z < 16; z++) {
                        var state = world.getBlockState(new BlockPos(x, ground(world, x, z) - 1, z));
                        boolean matches = name.equals("glacial_chasm") || name.equals("frozen_cliffs")
                                ? state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.SNOW_BLOCK)
                                : name.equals("painted_mountains") ? state.is(net.minecraft.tags.BlockTags.TERRACOTTA) || state.is(Blocks.RED_SAND)
                                : state.is(Blocks.SANDSTONE) || state.is(Blocks.SMOOTH_SANDSTONE) || state.is(Blocks.SAND);
                        if (matches) themed++;
                    }
                }
                MinecraftRedux.LOGGER.info("{} foundational terrain: {}/512 themed surface columns", name, themed);
                helper.assertTrue(themed > 384, name + " is missing its identifying surface: " + themed + "/512");
            }
        }
        helper.succeed();
    }

    private static int ground(ServerLevel world, int x, int z) {
        for (int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); y > world.getMinBuildHeight(); y--) {
            var state = world.getBlockState(new BlockPos(x, y - 1, z));
            if (state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || state.is(net.minecraft.tags.BlockTags.DIRT)
                    || state.is(net.minecraft.tags.BlockTags.SAND) || state.is(net.minecraft.tags.BlockTags.TERRACOTTA)
                    || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.SANDSTONE) || state.is(Blocks.SMOOTH_SANDSTONE)
                    || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)
                    || state.is(com.haugen.redux.content.stone.StoneContent.LIMESTONE.base())) return y;
        }
        return world.getMinBuildHeight();
    }

    private static ServerLevel world(GameTestHelper helper, ChunkGenerator generator, long seed) throws Exception {
        var server = helper.getLevel().getServer();
        var storageField = java.util.Arrays.stream(MinecraftServer.class.getDeclaredFields())
                .filter(field -> field.getType() == LevelStorageSource.LevelStorageAccess.class).findFirst().orElseThrow();
        storageField.setAccessible(true);
        var progress = new ChunkProgressListener() {
            public void updateSpawnPos(ChunkPos pos) {}
            public void onStatusChange(ChunkPos pos, ChunkStatus status) {}
            public void start() {}
            public void stop() {}
        };
        return new ServerLevel(server, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) storageField.get(server),
                new DerivedLevelData(server.getWorldData(), (ServerLevelData) helper.getLevel().getLevelData()),
                ResourceKey.create(Registries.DIMENSION, MinecraftRedux.id("landscape_regression_" + UUID.randomUUID())),
                new LevelStem(helper.getLevel().dimensionTypeRegistration(), generator), progress, false,
                net.minecraft.world.level.biome.BiomeManager.obfuscateSeed(seed), List.of(), false, null) {
            // ServerLevel's long constructor argument seeds biome zoom, not terrain. ChunkMap reads getSeed().
            @Override public long getSeed() { return SCREENSHOT_SEED; }
            @Override public void close() {
                // Process queued POI notifications before closing this isolated level's storage.
                server.tell(new net.minecraft.server.TickTask(server.getTickCount(), () -> {
                    try { super.close(); }
                    catch (java.io.IOException exception) { throw new java.io.UncheckedIOException(exception); }
                }));
            }
        };
    }
}
