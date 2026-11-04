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
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** The flat test world cannot reproduce synchronous manor generation; use an eligible noise world. */
public class CampChestGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "camp_chest_noise", timeoutTicks = 600)
    public void openCampChestInUnexploredForest(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        var storageField = Arrays.stream(MinecraftServer.class.getDeclaredFields())
                .filter(field -> field.getType() == LevelStorageSource.LevelStorageAccess.class).findFirst().orElseThrow();
        storageField.setAccessible(true);
        var storage = (LevelStorageSource.LevelStorageAccess) storageField.get(server);
        var optionsField = Arrays.stream(server.getWorldData().getClass().getDeclaredFields())
                .filter(field -> field.getType() == WorldOptions.class).findFirst().orElseThrow();
        optionsField.setAccessible(true);
        var original = (WorldOptions) optionsField.get(server.getWorldData());
        optionsField.set(server.getWorldData(), new WorldOptions(1234L, true, false));
        var biome = server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(
                ResourceKey.create(Registries.BIOME, MinecraftRedux.id("ancient_forest")));
        var settings = server.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator = new NoiseBasedChunkGenerator(new FixedBiomeSource(biome), settings);
        var stem = new LevelStem(helper.getLevel().dimensionTypeRegistration(), generator);
        var progress = new ChunkProgressListener() {
            public void updateSpawnPos(ChunkPos pos) {}
            public void onStatusChange(ChunkPos pos, net.minecraft.world.level.chunk.status.ChunkStatus status) {}
            public void start() {}
            public void stop() {}
        };
        try (var level = new ServerLevel(server, Util.backgroundExecutor(), storage,
                new DerivedLevelData(server.getWorldData(), (ServerLevelData) helper.getLevel().getLevelData()),
                ResourceKey.create(Registries.DIMENSION, MinecraftRedux.id("camp_repro_" + UUID.randomUUID())),
                stem, progress, false, 1234L, List.of(), false, null)) {
            var manor = server.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(
                    ResourceKey.create(Registries.STRUCTURE, MinecraftRedux.id("illager_manor")));
            var placements = level.getChunkSource().getGeneratorState().getPlacementsForStructure(manor);
            helper.assertTrue(!placements.isEmpty(), "The reproduction must include eligible manor placements");
            var chest = new ChestBlockEntity(new BlockPos(-784, 100, -752), Blocks.CHEST.defaultBlockState());
            chest.setLevel(level);
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, MinecraftRedux.id("chests/illager_camp")), 1L);
            var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            long started = System.nanoTime();
            try {
                var menu = chest.createMenu(0, player.getInventory(), player);
                long elapsed = System.nanoTime() - started;
                helper.assertTrue(menu != null, "Camp chest should open");
                helper.assertTrue(elapsed < 1_000_000_000L, "Opening the camp chest must not wait for manor generation");
                helper.assertTrue(java.util.stream.IntStream.range(0, chest.getContainerSize())
                                .mapToObj(chest::getItem).anyMatch(stack -> stack.is(net.minecraft.world.item.Items.FILLED_MAP)),
                        "Opening the chest must retain its explorer-map reward");
            } finally {
                // This isolated level isn't ticked by the server and is about to be closed.
                com.haugen.redux.worldgen.StructureLocateSearch.cancel(level);
            }
        } finally {
            optionsField.set(server.getWorldData(), original);
        }
        helper.succeed();
    }
}
