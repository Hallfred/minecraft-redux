package com.haugen.redux;

import com.haugen.redux.content.biome.BiomeEnvironment;
import com.haugen.redux.content.biome.NocturnalPlants;
import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.worldgen.LandscapeFeature;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

public class ThemedBiomeGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void surfaceChunkPassesRunAboveCaveBiomes(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var generator = helper.getLevel().getChunkSource().getGenerator();
        for (String theme : java.util.List.of("marble_cliffs", "grapevine_fields")) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 75, Blocks.COARSE_DIRT);
            terrain.caveBelow = true;
            helper.assertTrue(terrain.level.getBiome(BlockPos.ZERO).is(Biomes.DRIPSTONE_CAVES), "Origin must be underground");
            var feature = registry.get(MinecraftRedux.id(theme.equals("marble_cliffs") ? "terrain/marble_cliffs" : "terrain/terraces"));
            helper.assertTrue(feature.placeWithBiomeCheck(terrain.level, generator, RandomSource.create(9), BlockPos.ZERO),
                    "Surface terrain must run over a cave biome: " + theme);
            helper.assertTrue(terrain.count(theme.equals("marble_cliffs") ? ThemedBlocks.MARBLE : Blocks.TERRACOTTA) > 256,
                    "Loaded placement must build substantial biome terrain: " + theme);
            if (theme.equals("grapevine_fields")) {
                terrain.place(false, 9);
                helper.assertTrue(terrain.count(Blocks.OAK_LEAVES) + terrain.count(com.haugen.redux.content.plant.BiomePlants.GOLDEN_GRASS) > 10,
                        "Grapevine fields above caves must retain shrubs and grass");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void dripstoneCalciteRemainsAnAccent(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biome = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DRIPSTONE_CAVES);
        var feature = registries.registryOrThrow(Registries.PLACED_FEATURE).get(MinecraftRedux.id("cave/stone/dripstone_calcite"));
        long calcite = 0;
        for (int seed = 0; seed < 16; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), "grapevine_fields", 75, Blocks.STONE);
            var cave = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[]{WorldGenLevel.class},
                    (proxy, method, args) -> method.getName().equals("getBiome") ? biome : method.invoke(terrain.level, args));
            feature.placeWithBiomeCheck(cave, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), BlockPos.ZERO);
            long count = terrain.count(Blocks.CALCITE);
            calcite += count;
            helper.assertTrue(count < 256 * 56 / 5, "Calcite must occupy less than a fifth of the stone layer: " + count);
        }
        helper.assertTrue(calcite > 0, "Dripstone caves should retain occasional calcite patches");
        helper.assertTrue(biome.value().getGenerationSettings().features().stream().flatMap(HolderSet::stream)
                .anyMatch(holder -> holder.is(MinecraftRedux.id("cave/stone/dripstone_calcite"))), "Dripstone caves must use the sparse accent pass");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void removedDunesKeepVanillaDesertAndBeachClimateCells(GameTestHelper helper) {
        helper.assertTrue(com.haugen.redux.worldgen.ReduxBiomePlacement.select(Biomes.DESERT, 1, 0, -0.5F).equals(Biomes.DESERT),
                "Former blooming-dune desert cells must stay vanilla desert");
        helper.assertTrue(com.haugen.redux.worldgen.ReduxBiomePlacement.select(Biomes.BEACH, 1, 0, 0.5F).equals(Biomes.BEACH),
                "Warm beaches must stay vanilla beach");
        var all = net.minecraft.world.level.biome.Climate.Parameter.span(-1, 1);
        var emitted = new java.util.ArrayList<com.mojang.datafixers.util.Pair<net.minecraft.world.level.biome.Climate.ParameterPoint,
                net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>>>();
        boolean replaced = com.haugen.redux.worldgen.ReduxBiomePlacement.emit(emitted::add, Biomes.BEACH,
                all, all, all, all, net.minecraft.world.level.biome.Climate.Parameter.point(0.5F), 0);
        helper.assertTrue(!replaced && emitted.isEmpty(), "Broad shore entries must not replace warm beaches");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "wetland_chunk_generation", timeoutTicks = 1200)
    public void wetlandChunksHaveSupportedGrass(GameTestHelper helper) throws Exception {
        for (var wetland : java.util.List.of(ReduxBiomes.BAMBOO_WETLANDS, ReduxBiomes.MARSH)) {
            var key = net.minecraft.resources.ResourceKey.create(Registries.DIMENSION,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("minecraft-redux-gametest", wetland.location().getPath() + "_" + java.util.UUID.randomUUID()));
            var server = helper.getLevel().getServer();
            // GameTestServer creates only its flat overworld; open an isolated real noise world in its temporary save.
            var storageField = java.util.Arrays.stream(net.minecraft.server.MinecraftServer.class.getDeclaredFields())
                    .filter(field -> field.getType() == net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess.class).findFirst().orElseThrow();
            storageField.setAccessible(true);
            var storage = (net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess)storageField.get(server);
            var biome = server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(wetland);
            var settings = server.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS)
                    .getHolderOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD);
            var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(new net.minecraft.world.level.biome.FixedBiomeSource(biome), settings);
            var stem = new net.minecraft.world.level.dimension.LevelStem(helper.getLevel().dimensionTypeRegistration(), generator);
            var progress = new net.minecraft.server.level.progress.ChunkProgressListener() {
                public void updateSpawnPos(net.minecraft.world.level.ChunkPos pos) {}
                public void onStatusChange(net.minecraft.world.level.ChunkPos pos, net.minecraft.world.level.chunk.status.ChunkStatus status) {}
                public void start() {}
                public void stop() {}
            };
            try (var level = new ServerLevel(server, net.minecraft.Util.backgroundExecutor(), storage,
                    new net.minecraft.world.level.storage.DerivedLevelData(server.getWorldData(), (net.minecraft.world.level.storage.ServerLevelData)helper.getLevel().getLevelData()),
                    key, stem, progress, false, 1234L, java.util.List.of(), false, null)) {
                MinecraftRedux.LOGGER.info("Generating a real {} chunk through the full noise, terrain, and decoration pipeline", wetland.location());
                var chunk = level.getChunk(0, 0);
                helper.assertTrue(chunk.getNoiseBiome(0, 16, 0).is(wetland), "Chunk must use the requested wetland biome: " + wetland.location());
                var sampledChunks = new java.util.ArrayList<net.minecraft.world.level.chunk.LevelChunk>();
                sampledChunks.add(chunk);
                // Bamboo grows in noise patches. Feature additions change its placement seed,
                // so sample a neighborhood instead of requiring a stalk in one particular chunk.
                if (wetland.equals(ReduxBiomes.BAMBOO_WETLANDS)) {
                    for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++)
                        if (cx != 0 || cz != 0) sampledChunks.add(level.getChunk(cx, cz));
                }
                long peat = 0, bamboo = 0;
                for (var sampled : sampledChunks) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    var state = sampled.getBlockState(new BlockPos(x, y, z));
                    if (state.is(ThemedBlocks.PEAT_MUD)) peat++;
                    if (state.is(Blocks.BAMBOO)) bamboo++;
                }
                if (wetland.equals(ReduxBiomes.BAMBOO_WETLANDS)) helper.assertTrue(peat > 20 && bamboo > 10, "Full wetland generation needs peat and bamboo: peat=" + peat + " bamboo=" + bamboo);
                // Neighbors may place foliage before this chunk receives its raw terrain pass.
                var pending = level.getChunkSource().getChunk(32, 32, net.minecraft.world.level.chunk.status.ChunkStatus.CARVERS, true);
                BlockPos shortGrass = new BlockPos(518, 105, 520), tallGrass = new BlockPos(520, 105, 520);
                for (BlockPos plant : java.util.List.of(shortGrass, tallGrass)) {
                    int floor = pending.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, plant.getX() & 15, plant.getZ() & 15);
                    for (int y = Math.min(floor, 104); y < 104; y++) pending.setBlockState(plant.atY(y), Blocks.STONE.defaultBlockState(), false);
                    pending.setBlockState(plant.below(), Blocks.GRASS_BLOCK.defaultBlockState(), false);
                }
                pending.setBlockState(shortGrass, Blocks.SHORT_GRASS.defaultBlockState(), false);
                pending.setBlockState(tallGrass, Blocks.TALL_GRASS.defaultBlockState(), false);
                pending.setBlockState(tallGrass.above(), Blocks.TALL_GRASS.defaultBlockState().setValue(
                        net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), false);
                // Direct proto-chunk fixture writes need their pre-feature heightmaps refreshed.
                Heightmap.primeHeightmaps(pending, java.util.Set.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
                helper.assertTrue(pending.getPersistedStatus() == net.minecraft.world.level.chunk.status.ChunkStatus.CARVERS, "Grass regression must start before feature generation");
                level.getChunk(32, 32);
                for (BlockPos plant : java.util.List.of(shortGrass, tallGrass, tallGrass.above())) {
                    var state = level.getBlockState(plant);
                    helper.assertTrue(!state.is(Blocks.SHORT_GRASS) && !state.is(Blocks.TALL_GRASS),
                            "Terrain cuts must remove grass left above lowered ground in " + wetland.location() + " at " + plant);
                }
                MinecraftRedux.LOGGER.info("Real {} chunk finished: {} Mossy Peat blocks, {} bamboo blocks", wetland.location(), peat, bamboo);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void bambooWetlandsAreReachableAcrossWorldSeeds(GameTestHelper helper) {
        var climates = helper.getLevel().registryAccess().registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("overworld")).parameters();
        int total = 0;
        for (long seed : new long[]{1, 8675309, -2026}) {
            var sampler = net.minecraft.world.level.levelgen.RandomState.create(
                    helper.getLevel().registryAccess().registryOrThrow(Registries.NOISE_SETTINGS)
                            .getOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD),
                    helper.getLevel().registryAccess().registryOrThrow(Registries.NOISE).asLookup(), seed).sampler();
            int wetlands = 0;
            for (int x = -2048; x <= 2048; x += 64) for (int z = -2048; z <= 2048; z += 64)
                if (climates.findValue(sampler.sample(x, 16, z)).is(ReduxBiomes.BAMBOO_WETLANDS)) wetlands++;
            MinecraftRedux.LOGGER.info("Bamboo wetlands climate samples for seed {}: {}/4225", seed, wetlands);
            helper.assertTrue(wetlands > 0, "Bamboo Wetlands should be reachable in sampled warm lowlands for seed " + seed);
            total += wetlands;
        }
        helper.assertTrue(total > 0, "Wetland climate cells must actually win biome selection");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wetlandBiomesHaveAlligatorSpawns(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var biomes = access.registryOrThrow(Registries.BIOME);
        for (var key : java.util.List.of(ReduxBiomes.BAMBOO_WETLANDS, ReduxBiomes.TROPICAL_BASIN))
            helper.assertTrue(biomes.getOrThrow(key).getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE)
                    .unwrap().stream().anyMatch(spawn -> spawn.type == ReduxEntities.ALLIGATOR), "Missing wetland alligators");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void terrainsFormTerracesFloodedBambooAndSeaCaves(GameTestHelper helper) {
        Terrain terraces = new Terrain(helper.getLevel(), "grapevine_fields", 103, Blocks.GRASS_BLOCK);
        terraces.place(true, 7);
        helper.assertTrue(Math.abs(terraces.surface(8, 8) - 103) <= 3, "Soft terraces must retain the underlying hill profile");
        helper.assertTrue(terraces.count(Blocks.TERRACOTTA) > 256, "Terraces need a deep terracotta horizon");
        long flooded = 0, bamboo = 0, water = 0, marble = 0, flowers = 0;
        for (int seed = 0; seed < 16; seed++) {
            Terrain wetland = new Terrain(helper.getLevel(), "bamboo_wetlands", 66, ThemedBlocks.PEAT_MUD, seed, 0);
            wetland.place(true, 7); wetland.place(false, 7);
            flooded += wetland.blocks.values().stream().filter(state -> state.is(Blocks.BAMBOO) && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)).count();
            bamboo += wetland.count(Blocks.BAMBOO); water += wetland.count(Blocks.WATER);
            Terrain cliff = new Terrain(helper.getLevel(), "marble_cliffs", 65, Blocks.CALCITE, seed, 0);
            cliff.place(true, 9); cliff.place(false, 9);
            marble += cliff.count(ThemedBlocks.MARBLE); flowers += cliff.count(ThemedBlocks.BLUE_GROTTO_FLOWER);
            helper.assertTrue(cliff.surface(8, 8) >= 72, "Marble cliffs must rise above the sea");
            cliff.blocks.forEach((pos, state) -> {
                if (state.is(ThemedBlocks.BLUE_GROTTO_FLOWER)) helper.assertTrue(state.canSurvive(cliff.level, pos), "Grotto flora must stand on a solid ledge");
            });
        }
        helper.assertTrue(flooded > 0 && bamboo > 0,
                "Waterlogged bamboo stems should support living bamboo above deep water");
        helper.assertTrue(water > 200, "Wetlands need deep flooded channels");
        helper.assertTrue(marble > 16000 && flowers > 0, "Cliff systems need substantial white rock and occasional planted grottoes");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vanillaBambooHoldsWaterAndCanGrowThroughIt(GameTestHelper helper) {
        var level = helper.getLevel();
        var wet = net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos.below(), ThemedBlocks.PEAT_MUD.defaultBlockState());
        for (int dy = 0; dy < 4; dy++) level.setBlockAndUpdate(pos.above(dy), Blocks.WATER.defaultBlockState());
        BlockState bamboo = Blocks.BAMBOO.defaultBlockState().setValue(wet, true);
        level.setBlockAndUpdate(pos, bamboo);
        helper.assertTrue(bamboo.canSurvive(level, pos) && bamboo.getFluidState().isSource(), "Regular bamboo must hold source water on peat");
        helper.assertTrue(bamboo.getBlock().asItem() == Items.BAMBOO, "Waterlogged bamboo must use the vanilla item");
        ((net.minecraft.world.level.block.BonemealableBlock)Blocks.BAMBOO).performBonemeal(level, RandomSource.create(0), pos, bamboo);
        helper.assertTrue(level.getBlockState(pos.above()).is(Blocks.BAMBOO) && level.getBlockState(pos.above()).getValue(wet), "Bonemeal must grow bamboo through water");
        ((net.minecraft.world.level.block.BonemealableBlock)Blocks.BAMBOO).performBonemeal(level, RandomSource.create(0), pos, bamboo);
        helper.assertTrue(level.getBlockState(pos.above(2)).is(Blocks.BAMBOO), "Repeated bonemeal on the base must grow the submerged tip");
        var waterloggable = (net.minecraft.world.level.block.SimpleWaterloggedBlock)Blocks.BAMBOO;
        ItemStack bucket = waterloggable.pickupBlock(helper.makeMockPlayer(GameType.SURVIVAL), level, pos, bamboo);
        helper.assertTrue(bucket.is(Items.WATER_BUCKET) && level.getBlockState(pos).is(Blocks.BAMBOO) && !level.getBlockState(pos).getValue(wet), "A bucket must drain the bamboo without replacing it");
        helper.assertTrue(waterloggable.placeLiquid(level, pos, level.getBlockState(pos), net.minecraft.world.level.material.Fluids.WATER.getSource(false)), "Water buckets must refill the same bamboo block");
        level.destroyBlock(pos, false);
        helper.assertTrue(level.getBlockState(pos).is(Blocks.WATER), "Breaking waterlogged bamboo must leave water behind");
        var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var items = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        for (String name : java.util.List.of("flooded_bamboo", "snapdragon", "olive_log", "olives")) {
            helper.assertTrue(!blocks.containsKey(MinecraftRedux.id(name)) && !items.containsKey(MinecraftRedux.id(name)), "Retired content must not be registered: " + name);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fittingBiomesHaveGrassAndGrottoFlowers(GameTestHelper helper) {
        for (String theme : java.util.List.of("cypress_fields", "grapevine_fields", "alpine_meadows", "tropical_basin", "golden_wilds")) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 75, Blocks.GRASS_BLOCK);
            terrain.place(false, 7);
            long cover = theme.equals("grapevine_fields")
                    ? terrain.count(com.haugen.redux.content.plant.BiomePlants.GOLDEN_GRASS) + terrain.count(Blocks.OAK_LEAVES)
                    : terrain.count(Blocks.SHORT_GRASS) + terrain.count(Blocks.TALL_GRASS);
            helper.assertTrue(cover > 10, "Missing biome ground cover in " + theme);
        }
        long flowers = 0;
        for (int seed = 0; seed < 16; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), "marble_cliffs", 65, Blocks.CALCITE, seed, 0);
            terrain.place(true, 7);
            terrain.place(false, 7);
            for (var entry : terrain.blocks.entrySet()) if (entry.getValue().is(ThemedBlocks.BLUE_GROTTO_FLOWER)) {
                helper.assertTrue(entry.getKey().getY() == 63 && entry.getValue().canSurvive(terrain.level, entry.getKey()), "Blue flowers need solid grotto ledges");
                flowers++;
            }
        }
        helper.assertTrue(flowers > 0, "Marble grottoes must generate blue flowers");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void stonePillarsGenerateTallWeatheredStacks(GameTestHelper helper) {
        for (String theme : java.util.List.of("cypress_fields", "alpine_meadows", "petrified_badlands", "marble_cliffs")) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 85, Blocks.GRASS_BLOCK);
            boolean placed = new com.haugen.redux.worldgen.StonePillarFeature().place(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.INSTANCE,
                    terrain.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(42), new BlockPos(8, 85, 8));
            helper.assertTrue(placed && terrain.blocks.entrySet().stream().anyMatch(entry -> entry.getKey().getY() >= 90), "Missing tall stone pillar in " + theme);
            helper.assertTrue(terrain.count(theme.equals("marble_cliffs") ? ThemedBlocks.MARBLE : Blocks.STONE) > 5, "Pillars must use the fitting rock palette");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void slopesAndSoilStayNaturalAcrossChunkBorders(GameTestHelper helper) {
        for (String theme : java.util.List.of("grapevine_fields", "cypress_fields", "tropical_basin")) {
            int height = theme.equals("tropical_basin") ? 82 : 105;
            Terrain forward = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, 1234, 4);
            Terrain reverse = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, 1234, 4);
            Terrain otherSeed = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, 8765, 4);
            for (int origin : new int[]{-16, 0, 16}) { forward.placeAt(true, 7, origin, 0); otherSeed.placeAt(true, 7, origin, 0); }
            for (int origin : new int[]{16, 0, -16}) reverse.placeAt(true, 99, origin, 0);
            helper.assertTrue(forward.blocks.equals(reverse.blocks), "Terrain must not depend on chunk order or feature RNG: " + theme);
            helper.assertTrue(!forward.blocks.equals(otherSeed.blocks), "World seeds must change terrain detail: " + theme);
            if (theme.equals("grapevine_fields")) {
                helper.assertTrue(forward.count(Blocks.GRASS_BLOCK) > 0 && forward.count(Blocks.COARSE_DIRT) > 0,
                        "Grapevine terraces need mixed grass patches and exposed soil");
                forward.blocks.forEach((pos, state) -> {
                    if (state.is(Blocks.GRASS_BLOCK)) helper.assertTrue(pos.getY() == forward.surface(pos.getX(), pos.getZ()) - 1,
                            "Grass patches must stay on the surface");
                });
            }
            int minDepth = 100, maxDepth = 0;
            for (int x = -15; x < 31; x++) for (int z = 1; z < 15; z++) {
                int top = forward.surface(x, z);
                helper.assertTrue(Math.abs(top - forward.surface(x + 1, z)) <= 3, "Artificial slope wall at " + theme + " x=" + x);
                int depth = 0;
                while (depth < 20) {
                    BlockState soil = forward.get(new BlockPos(x, top - depth - 1, z));
                    if (!soil.is(Blocks.GRASS_BLOCK) && !soil.is(Blocks.DIRT) && !soil.is(Blocks.COARSE_DIRT) && !soil.is(Blocks.TERRACOTTA)) break;
                    depth++;
                }
                minDepth = Math.min(minDepth, depth); maxDepth = Math.max(maxDepth, depth);
            }
            helper.assertTrue(minDepth >= 3 && maxDepth > minDepth, "Soil horizons must be deep and vary in thickness: " + theme);
        }
        Terrain cave = new Terrain(helper.getLevel(), "grapevine_fields", 103, Blocks.GRASS_BLOCK);
        BlockPos air = new BlockPos(8, 98, 8);
        cave.blocks.put(air, Blocks.AIR.defaultBlockState()); cave.place(true, 7);
        helper.assertTrue(cave.get(air).isAir(), "Deep soil must not fill existing caves");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void forestsFossilsAndRareSpringsActuallyGenerate(GameTestHelper helper) {
        long ancient = 0, fossils = 0, springs = 0, vents = 0, petrifiedWood = 0, ash = 0;
        for (int seed = 0; seed < 96; seed++) {
            Terrain forest = new Terrain(helper.getLevel(), "ancient_forest", 85, Blocks.PODZOL);
            forest.place(false, seed); ancient += forest.count(Blocks.OAK_LOG);
            Terrain badlands = new Terrain(helper.getLevel(), "petrified_badlands", 85, Blocks.WHITE_TERRACOTTA);
            badlands.place(false, seed); fossils += badlands.count(Blocks.BONE_BLOCK);
            badlands.blocks.forEach((pos, state) -> {
                if (state.is(Blocks.BONE_BLOCK)) helper.assertTrue(pos.getY() <= 85, "Fossil ribs must be sunk into the ground");
            });
            petrifiedWood += badlands.count(ThemedBlocks.CHARRED_WOOD); ash += badlands.count(ThemedBlocks.ASH);
            Terrain cypress = new Terrain(helper.getLevel(), "cypress_fields", 75, Blocks.GRASS_BLOCK);
            cypress.placePools(seed); springs += cypress.count(ThemedBlocks.SPRING_LIMESTONE);
            Terrain basin = new Terrain(helper.getLevel(), "tropical_basin", 70, Blocks.GRASS_BLOCK);
            basin.placePools(seed); vents += basin.count(ThemedBlocks.STEAM_VENT);
        }
        helper.assertTrue(ancient > 500 && fossils > 100 && springs > 0 && vents > 0,
                "Missing generated landmarks: ancient=" + ancient + ", fossils=" + fossils + ", springs=" + springs + ", vents=" + vents);
        helper.assertTrue(petrifiedWood > 100 && ash > 1000, "Petrified trunks and gray ash must generate on white terracotta");
        long powder = 0, ice = 0;
        for (int seed = 0; seed < 8; seed++) {
            Terrain massif = new Terrain(helper.getLevel(), "alpine_massif", 150, ThemedBlocks.SCREE, seed, 0);
            massif.place(true, 1); massif.place(false, 2);
            powder += massif.count(Blocks.POWDER_SNOW); ice += massif.count(Blocks.PACKED_ICE);
        }
        helper.assertTrue(powder > 100 && ice > 100, "Massif needs coherent powder-snow drifts and permafrost pockets");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void peatCanBeHoedAndSupportsAcceleratedCrops(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, ThemedBlocks.PEAT_MUD.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(level.getBlockState(pos).is(ThemedBlocks.PEAT_FARMLAND), "Hoe must till peat into peat farmland");
        level.setBlockAndUpdate(pos.east(), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(pos.above(2), Blocks.GLOWSTONE.defaultBlockState());
        var crop = Blocks.WHEAT.defaultBlockState();
        helper.assertTrue(crop.canSurvive(level, pos.above()), "Wheat must survive on peat farmland");
        int peatAge = 0, normalAge = 0;
        for (int trial = 0; trial < 128; trial++) {
            for (boolean peat : new boolean[]{false, true}) {
                level.setBlockAndUpdate(pos, (peat ? ThemedBlocks.PEAT_FARMLAND : Blocks.FARMLAND).defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                level.setBlockAndUpdate(pos.above(), crop);
                var random = RandomSource.create(trial);
                for (int tick = 0; tick < 12; tick++) {
                    level.getBlockState(pos).randomTick(level, pos, random);
                    level.getBlockState(pos.above()).randomTick(level, pos.above(), random);
                }
                int age = level.getBlockState(pos.above()).getValue(CropBlock.AGE);
                if (peat) peatAge += age; else normalAge += age;
            }
        }
        helper.assertTrue(peatAge > normalAge * 1.4, "Moist peat should grow crops faster: " + peatAge + " vs " + normalAge);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void springsRestoreHealthAndVentsLaunchSwimmers(GameTestHelper helper) {
        var level = helper.getLevel();
        var pig = helper.spawn(EntityType.PIG, new BlockPos(2, 3, 2));
        pig.setNoAi(true); pig.setHealth(5);
        BlockPos floor = pig.blockPosition().below();
        level.setBlockAndUpdate(floor, ThemedBlocks.SPRING_LIMESTONE.defaultBlockState());
        BiomeEnvironment.applyWaterEffects(level, pig, 20);
        helper.assertTrue(pig.hasEffect(BiomeEnvironment.RESTORATION), "Spring limestone must grant Restoration");
        BiomeEnvironment.RESTORATION.value().applyEffectTick(pig, 0);
        helper.assertTrue(pig.getHealth() > 5, "Restoration must heal");
        level.setBlockAndUpdate(floor, ThemedBlocks.STEAM_VENT.defaultBlockState());
        BiomeEnvironment.applyWaterEffects(level, pig, 30);
        helper.assertTrue(pig.getDeltaMovement().y >= 0.85, "Vents must launch swimmers");
        pig.setShiftKeyDown(true); pig.setDeltaMovement(Vec3.ZERO);
        BiomeEnvironment.applyWaterEffects(level, pig, 40);
        helper.assertTrue(pig.getDeltaMovement().y == 0, "Sneaking must let players avoid vent launch");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void charredWoodDropsShards(GameTestHelper helper) {
        var drops = Block.getDrops(ThemedBlocks.CHARRED_WOOD.defaultBlockState(), helper.getLevel(),
                helper.absolutePos(new BlockPos(2, 2, 2)), null, null, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ThemedBlocks.PETRIFIED_SHARD) && drops.getFirst().getCount() == 3,
                "Petrified wood must yield shards instead of timber");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void allAshLayersAreSafeOnContact(GameTestHelper helper) {
        var thin = helper.spawn(EntityType.PIG, new BlockPos(2, 3, 2));
        var thick = helper.spawn(EntityType.PIG, new BlockPos(4, 3, 2));
        thin.setNoAi(true); thick.setNoAi(true);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 2, 2), ThemedBlocks.ASH.defaultBlockState());
        helper.setBlock(new BlockPos(4, 2, 2), ThemedBlocks.ASH.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 8));
        helper.runAtTickTime(5, () -> {
            // NoAI mobs are stationary. Move them through real block collision before checking damage.
            thin.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -2, 0));
            thick.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -2, 0));
        });
        helper.runAtTickTime(35, () -> {
            helper.assertTrue(thin.getHealth() == thin.getMaxHealth(), "Thin ash layers must be safe on contact");
            helper.assertTrue(thick.getHealth() == thick.getMaxHealth(), "Full ash layers must also be safe on contact");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void alpineTreesReuseTallTaigaSpruce(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(5, 2, 5));
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, 26, 4))) {
            level.setBlock(pos, pos.getY() < base.getY() ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        helper.assertTrue(LandscapeFeature.tallSpruce(level, base, RandomSource.create(3), level.getChunkSource().getGenerator()),
                "The reused taiga feature must grow on alpine soil");
        int logs = 0;
        for (int y = 0; y < 26; y++) if (level.getBlockState(base.above(y)).is(Blocks.SPRUCE_LOG)) logs++;
        helper.assertTrue(logs >= 15, "Alpine spruce must use the tall taiga trunk");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "themed_lightning", timeoutTicks = 40)
    public void actualLightningConvertsScorchedSand(GameTestHelper helper) {
        helper.setBiome(ReduxBiomes.SCORCHED_DUNES);
        var level = helper.getLevel();
        BlockPos sand = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(sand.below(), Blocks.RED_SANDSTONE.defaultBlockState());
        level.setBlockAndUpdate(sand, Blocks.RED_SAND.defaultBlockState());
        var bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.setVisualOnly(true); bolt.moveTo(Vec3.atBottomCenterOf(sand.above())); level.addFreshEntity(bolt);
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(level.getBlockState(sand).is(ThemedBlocks.FULGURITE), "Lightning mixin must form lightning glass");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "themed_night", timeoutTicks = 280)
    public void undergrowthChangesRealLightBetweenNightAndDay(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos moss = helper.absolutePos(new BlockPos(4, 3, 4));
        // Keep unrelated light sources from other test structures out of the measurement.
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -2; y <= 3; y++)
            level.setBlockAndUpdate(moss.offset(x, y, z), (Math.abs(x) == 3 || Math.abs(z) == 3 || y == -2 || y == 3 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        level.setDayTime(18000);
        level.setBlockAndUpdate(moss, ThemedBlocks.LUMINOUS_MOSS.defaultBlockState());
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(level.getBlockState(moss).getLightEmission() == 4, "Moss must emit level 4 light at night");
            helper.assertTrue(level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, moss.above()) >= 3, "Moss must illuminate neighboring air, not only report an emissive state");
            level.setDayTime(1000); level.scheduleTick(moss, ThemedBlocks.LUMINOUS_MOSS, 1);
        });
        helper.runAtTickTime(250, () -> {
            helper.assertTrue(level.getBlockState(moss).getLightEmission() == 0, "Moss must stop glowing during daytime");
            helper.assertTrue(level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, moss.above()) == 0, "Daytime light must also leave the light engine: " + level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, moss.above()));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void ancientRootsReachUnevenGround(GameTestHelper helper) {
        for (int slope : new int[]{0, 3, -3}) {
            Terrain terrain = new Terrain(helper.getLevel(), "ancient_forest", 90, Blocks.PODZOL, 1234, slope);
            LandscapeFeature.ancientTree(terrain.level, new BlockPos(0, 90, 0), RandomSource.create(3));
            helper.assertTrue(terrain.count(Blocks.OAK_LOG) > 200, "Ancient tree must grow on gentle slopes");
            helper.assertTrue(terrain.count(Blocks.OAK_LEAVES) > 500, "The large canopy must use regular oak leaves");
            helper.assertTrue(terrain.blocks.values().stream().allMatch(state -> state.is(Blocks.OAK_LOG) || state.is(Blocks.OAK_LEAVES)),
                    "The retained giant-tree shape must be built entirely from ordinary oak");
            for (var entry : terrain.blocks.entrySet()) {
                BlockPos p = entry.getKey();
                if (!entry.getValue().is(Blocks.OAK_LOG) || p.getY() > 94) continue;
                helper.assertTrue(!terrain.get(p.below()).isAir(), "Trunk bases and buttress roots must reach ground: " + p);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void ancientOaksHaveConnectedBranchesNaturalLeavesAndVariedCrowns(GameTestHelper helper) {
        var variants = new java.util.HashSet<Integer>();
        for (int seed = 0; seed < 8; seed++) {
            Terrain forest = new Terrain(helper.getLevel(), "ancient_forest", 90, Blocks.PODZOL);
            LandscapeFeature.ancientTree(forest.level, new BlockPos(0, 90, 0), RandomSource.create(seed));
            helper.assertTrue(forest.count(Blocks.OAK_LOG) > 200 && forest.count(Blocks.OAK_LEAVES) > 500,
                    "Organic trees must retain their giant scale: logs=" + forest.count(Blocks.OAK_LOG) + " leaves=" + forest.count(Blocks.OAK_LEAVES));
            var wood = forest.blocks.entrySet().stream().filter(entry -> entry.getValue().is(Blocks.OAK_LOG))
                    .map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet());
            var visited = new java.util.HashSet<BlockPos>();
            var queue = new java.util.ArrayDeque<BlockPos>();
            queue.add(new BlockPos(0, 90, 0)); visited.add(queue.getFirst());
            while (!queue.isEmpty()) {
                var current = queue.removeFirst();
                for (var side : Direction.values()) {
                    var neighbor = current.relative(side);
                    if (wood.contains(neighbor) && visited.add(neighbor)) queue.addLast(neighbor);
                }
            }
            helper.assertTrue(visited.containsAll(wood), "Branches and roots need a connected woody skeleton");
            long limbs = wood.stream().filter(pos -> pos.getY() > 100 && Math.abs(pos.getX()) + Math.abs(pos.getZ()) > 4).count();
            helper.assertTrue(limbs > 20, "Ancient oaks need real lateral branches, not only a thick straight column");
            var foliage = forest.blocks.entrySet().stream().filter(entry -> entry.getValue().is(Blocks.OAK_LEAVES)).toList();
            int bottom = foliage.stream().mapToInt(entry -> entry.getKey().getY()).min().orElseThrow();
            int top = foliage.stream().mapToInt(entry -> entry.getKey().getY()).max().orElseThrow();
            helper.assertTrue(top - bottom >= 12, "Overlapping crown clusters need varied vertical attachments: seed=" + seed + " span=" + (top - bottom));
            helper.assertTrue(foliage.stream().anyMatch(entry -> !forest.get(new BlockPos(-entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ())).is(Blocks.OAK_LEAVES)),
                    "Crowns should have irregular outlines instead of mirrored circular layers");
            for (var entry : foliage) helper.assertTrue(!entry.getValue().getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)
                            && entry.getValue().getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) <= 6,
                    "Natural leaves must have a valid distance to a supporting branch");
            helper.assertTrue(forest.blocks.keySet().stream().allMatch(pos -> Math.abs(pos.getX()) <= 15 && Math.abs(pos.getZ()) <= 15),
                    "Giant crowns must stay within neighboring generation chunks");
            variants.add(forest.blocks.hashCode());
            Terrain repeat = new Terrain(helper.getLevel(), "ancient_forest", 90, Blocks.PODZOL);
            LandscapeFeature.ancientTree(repeat.level, new BlockPos(0, 90, 0), RandomSource.create(seed));
            helper.assertTrue(repeat.blocks.equals(forest.blocks), "A tree's shape must be reproducible from its placement seed");
        }
        helper.assertTrue(variants.size() == 8, "Different placement seeds must produce distinct silhouettes");
        Terrain blocked = new Terrain(helper.getLevel(), "ancient_forest", 90, Blocks.PODZOL);
        blocked.blocks.put(new BlockPos(0, 102, 0), Blocks.BRICKS.defaultBlockState());
        LandscapeFeature.ancientTree(blocked.level, new BlockPos(0, 90, 0), RandomSource.create(3));
        helper.assertTrue(blocked.blocks.size() == 1, "Rejected trees must not leave partial trunks or overwrite obstructions");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void ancientForestHasRegularMossAndRareMatureSnifferPlants(GameTestHelper helper) {
        long moss = 0, torchflowers = 0, pitcherLower = 0, pitcherUpper = 0;
        int torchflowerChunks = 0, pitcherChunks = 0;
        var features = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (int seed = 0; seed < 128; seed++) {
            Terrain forest = new Terrain(helper.getLevel(), "ancient_forest", 85, ThemedBlocks.LUMINOUS_MOSS);
            for (String name : java.util.List.of("regular_moss", "rare_torchflowers", "rare_pitcher_plants"))
                features.get(MinecraftRedux.id("vegetation/" + name)).placeWithBiomeCheck(forest.level,
                        helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed * 341873128712L + name.hashCode()), BlockPos.ZERO);
            moss += forest.count(Blocks.MOSS_BLOCK); torchflowers += forest.count(Blocks.TORCHFLOWER);
            if (forest.count(Blocks.TORCHFLOWER) > 0) torchflowerChunks++;
            if (forest.count(Blocks.PITCHER_PLANT) > 0) pitcherChunks++;
            for (var entry : forest.blocks.entrySet()) {
                var state = entry.getValue(); var pos = entry.getKey();
                if (state.is(Blocks.TORCHFLOWER) || state.is(Blocks.PITCHER_PLANT))
                    helper.assertTrue(state.canSurvive(forest.level, pos), "Ancient flowers need valid forest-floor support");
                if (state.is(Blocks.PITCHER_PLANT)) {
                    boolean lower = state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF)
                            == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER;
                    if (lower) pitcherLower++; else pitcherUpper++;
                    helper.assertTrue(forest.get(lower ? pos.above() : pos.below()).is(Blocks.PITCHER_PLANT), "Mature pitcher plants must have both halves");
                }
            }
        }
        helper.assertTrue(moss > 100 && torchflowers > 0 && pitcherLower > 0 && pitcherLower == pitcherUpper,
                "Regular moss and both mature rare plants must generate: moss=" + moss + " torchflower=" + torchflowers + " pitcher=" + pitcherLower);
        helper.assertTrue(torchflowerChunks < 32 && pitcherChunks < 32, "Sniffer plants should remain occasional finds rather than common ground cover");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void palmVariantsGrowWithoutCoconutCrops(GameTestHelper helper) {
        var features = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (String variant : java.util.List.of("original", "straight", "wrought", "messy")) {
            Terrain terrain = new Terrain(helper.getLevel(), "tropical_basin", 90, Blocks.GRASS_BLOCK);
            boolean placed = features.get(MinecraftRedux.id("palm_" + variant)).place(terrain.level,
                    helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(3), new BlockPos(0, 90, 0));
            helper.assertTrue(placed && terrain.count(com.haugen.redux.registry.ReduxBlocks.PALM_LOG) > 0
                            && terrain.count(com.haugen.redux.registry.ReduxBlocks.PALM_LEAVES) > 0,
                    "Palm variant must still grow after removing the fruit decorator: " + variant);
            helper.assertTrue(terrain.blocks.values().stream().noneMatch(state ->
                            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(MinecraftRedux.id("coconut"))),
                    "Palm generation must not place coconut crops");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void goldenGrassIsOneBlockAndCollectsWithShears(GameTestHelper helper) {
        var grass = com.haugen.redux.content.plant.BiomePlants.GOLDEN_GRASS;
        var level = helper.getLevel();
        BlockPos p = helper.absolutePos(new BlockPos(2, 2, 2));
        for (Block soil : java.util.List.of(Blocks.SAND, Blocks.GRASS_BLOCK, Blocks.TERRACOTTA)) {
            level.setBlock(p.below(), soil.defaultBlockState(), 3);
            helper.assertTrue(grass.defaultBlockState().canSurvive(level, p), "Golden Grass must survive on " + soil);
            level.setBlock(p, grass.defaultBlockState(), 3);
            helper.assertTrue(level.getBlockState(p.above()).isAir(), "Golden Grass must occupy one block");
            var drops = Block.getDrops(grass.defaultBlockState(), level, p, null, null, new ItemStack(Items.SHEARS));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(grass.asItem()), "Shears must collect Golden Grass");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void ancientForestHasOnePodzolLayerOverDeepDirt(GameTestHelper helper) {
        for (long seed : new long[]{1, 52, -2026}) {
            Terrain forest = new Terrain(helper.getLevel(), "ancient_forest", 85, Blocks.PODZOL, seed, 0);
            forest.place(true, 7);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                helper.assertTrue(forest.get(new BlockPos(x, 84, z)).is(Blocks.PODZOL), "Podzol belongs on the forest surface");
                for (int depth = 1; depth <= 3; depth++)
                    helper.assertTrue(forest.get(new BlockPos(x, 84 - depth, z)).is(Blocks.DIRT), "Forest subsoil must be dirt, not stacked podzol");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void marshDeltasAreAttachedAndFormWaterWithMudBanks(GameTestHelper helper) {
        var marsh = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(ReduxBiomes.MARSH);
        var configured = net.minecraft.resources.ResourceKey.create(Registries.CONFIGURED_FEATURE, MinecraftRedux.id("marsh_delta"));
        var attached = marsh.getGenerationSettings().features().stream().flatMap(HolderSet::stream)
                .filter(holder -> holder.value().feature().is(configured)).findFirst();
        helper.assertTrue(attached.isPresent(), "Marsh deltas must be attached to biome generation");
        var delta = attached.orElseThrow().value();
        long water = 0, mud = 0;
        for (int seed = 0; seed < 24; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), "marsh", 64, Blocks.GRASS_BLOCK);
            delta.placeWithBiomeCheck(terrain.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed * 341873128712L + 132897987541L), new BlockPos(0, 64, 0));
            water += terrain.count(Blocks.WATER); mud += terrain.count(Blocks.MUD);
            terrain.blocks.forEach((p, state) -> helper.assertTrue(!terrain.get(p.below()).isAir(), "Delta banks and water must remain supported"));
        }
        helper.assertTrue(water > 0 && mud > 0, "Marsh deltas need water pools and muddy banks");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 220)
    public void penguinsRemainHealthyInPowderSnow(GameTestHelper helper) {
        for (int x = 1; x <= 6; x++) for (int z = 1; z <= 3; z++) {
            helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, z), Blocks.POWDER_SNOW);
            helper.setBlock(new BlockPos(x, 3, z), Blocks.POWDER_SNOW);
        }
        var penguin = helper.spawn(com.haugen.redux.registry.ReduxEntities.PENGUIN.get(), new BlockPos(2, 2, 2));
        var pig = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 2));
        // Freezing runs in the AI-enabled living tick; immobilize them without disabling that tick.
        penguin.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        penguin.setNoGravity(true); pig.setNoGravity(true);
        helper.assertTrue(!penguin.canFreeze(), "Penguins must use vanilla freezing immunity");
        helper.onEachTick(() -> {
            penguin.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -0.01, 0));
            pig.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -0.01, 0));
        });
        helper.runAtTickTime(190, () -> {
            helper.assertTrue(pig.getTicksFrozen() > 0 && pig.getHealth() < pig.getMaxHealth(), "Control animal must experience real powder-snow freezing: frozen=" + pig.getTicksFrozen() + " health=" + pig.getHealth() + " pos=" + pig.blockPosition());
            helper.assertTrue(penguin.getTicksFrozen() == 0 && penguin.getHealth() == penguin.getMaxHealth(), "Penguins must remain unfrozen and unharmed");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wetlandHillsBecomeFlatFloodplains(GameTestHelper helper) {
        for (String theme : java.util.List.of("marsh", "bamboo_wetlands")) {
            long water = 0;
            for (int height : new int[]{67, 85, 105}) for (long seed : new long[]{1, 1234, -2026}) {
                Terrain terrain = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, seed, 4);
                Terrain reverse = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, seed, 4);
                for (int origin : new int[]{-16, 0, 16}) terrain.placeAt(true, 7, origin, 0);
                for (int origin : new int[]{16, 0, -16}) reverse.placeAt(true, 99, origin, 0);
                helper.assertTrue(terrain.blocks.equals(reverse.blocks), "Wetland floors must match across chunk order and feature RNG");
                int lowest = 100, highest = 0;
                for (int x = -15; x < 31; x++) for (int z = 1; z < 15; z++) {
                    int floor = terrain.surface(x, z);
                    lowest = Math.min(lowest, floor); highest = Math.max(highest, floor);
                    helper.assertTrue(floor >= 57 && floor <= 66, "Wetland hills should become low floodplains: " + theme + " y=" + floor);
                    helper.assertTrue(Math.abs(floor - terrain.surface(x + 1, z)) <= 1, "Wetland channels should have gentle banks");
                }
                helper.assertTrue(highest - lowest <= 7, "Wetland interiors must remain mostly flat");
                water += terrain.count(Blocks.WATER);
                terrain.blocks.forEach((p, state) -> {
                    if (state.is(Blocks.WATER)) helper.assertTrue(p.getY() < 63, "Wetland water must share sea level");
                });
            }
            helper.assertTrue(water > 2000, "Wetlands need substantial standing water: " + theme);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wetlandBanksGraduallyMeetNeighboringHills(GameTestHelper helper) {
        for (String theme : java.util.List.of("marsh", "bamboo_wetlands")) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 90, Blocks.GRASS_BLOCK);
            terrain.biomeBoundaryX = 32;
            for (int origin : new int[]{-32, -16, 0, 16}) terrain.placeAt(true, 7, origin, 0);
            helper.assertTrue(terrain.surface(-31, 8) < 67, "Wetland interiors should be low even beside a hill");
            helper.assertTrue(terrain.surface(31, 8) >= 88, "Wetland banks should rejoin neighboring terrain");
            for (int x = -31; x < 32; x++)
                helper.assertTrue(Math.abs(terrain.surface(x, 8) - terrain.surface(x + 1, 8)) <= 3, "Wetland borders must slope instead of forming walls");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void pumpkinPatchesFollowDryGroundAndAvoidWater(GameTestHelper helper) {
        var feature = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(MinecraftRedux.id("pumpkin_patch_feature"));
        Terrain dry = new Terrain(helper.getLevel(), "marsh", 85, Blocks.GRASS_BLOCK, 1234, 3);
        Terrain wet = new Terrain(helper.getLevel(), "marsh", 85, Blocks.MUD);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            wet.blocks.put(new BlockPos(x, 85, z), Blocks.WATER.defaultBlockState());
        for (int seed = 0; seed < 24; seed++) {
            feature.place(dry.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), new BlockPos(8, 85, 8));
            feature.place(wet.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), new BlockPos(8, 85, 8));
        }
        helper.assertTrue(dry.count(Blocks.PUMPKIN) > 5, "Pumpkin patches must still grow on uneven dry ground");
        helper.assertTrue(wet.count(Blocks.PUMPKIN) == 0, "Pumpkins must not replace water or float above it");
        dry.blocks.forEach((pos, state) -> {
            if (state.is(Blocks.PUMPKIN)) helper.assertTrue(dry.get(pos.below()).is(Blocks.GRASS_BLOCK), "Pumpkins need soil directly below them");
        });
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void surfaceSpringsRequireCompleteSupportedBasins(GameTestHelper helper) {
        long water = 0;
        for (int seed = 0; seed < 96; seed++) {
            Terrain flat = new Terrain(helper.getLevel(), "cypress_fields", 75, Blocks.GRASS_BLOCK);
            flat.placePools(seed);
            water += flat.count(Blocks.WATER);
            flat.blocks.forEach((pos, state) -> {
                if (!state.is(Blocks.WATER)) return;
                helper.assertTrue(!flat.get(pos.below()).isAir(), "Spring water needs a complete floor");
                for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL)
                    helper.assertTrue(!flat.get(pos.relative(side)).isAir(), "Spring water must be enclosed by water or banks");
            });
            Terrain cave = new Terrain(helper.getLevel(), "cypress_fields", 75, Blocks.GRASS_BLOCK);
            for (int x = 4; x <= 11; x++) for (int z = 4; z <= 11; z++)
                cave.blocks.put(new BlockPos(x, 72, z), Blocks.AIR.defaultBlockState());
            var original = new HashMap<>(cave.blocks);
            cave.placePools(seed);
            helper.assertTrue(cave.blocks.equals(original), "Rejected springs must not partially excavate cave ceilings");
            Terrain slope = new Terrain(helper.getLevel(), "cypress_fields", 75, Blocks.GRASS_BLOCK, 1234, 1);
            slope.placePools(seed);
            helper.assertTrue(slope.blocks.isEmpty(), "Steep slopes must not produce broken water shelves");
        }
        helper.assertTrue(water > 0, "Valid flat basins must still generate springs");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tropicalVinesHangFromTreesAndStayShort(GameTestHelper helper) {
        Terrain forest = new Terrain(helper.getLevel(), "tropical_basin", 85, Blocks.GRASS_BLOCK);
        for (int x = 3; x <= 12; x++) for (int z = 3; z <= 12; z++)
            forest.blocks.put(new BlockPos(x, 97, z), Blocks.JUNGLE_LEAVES.defaultBlockState());
        for (int seed = 0; seed < 12; seed++) forest.place(false, seed);
        helper.assertTrue(forest.count(Blocks.VINE) > 0, "Tropical tree canopies should have occasional vines");
        forest.blocks.forEach((pos, state) -> {
            if (!state.is(Blocks.VINE)) return;
            helper.assertTrue(state.canSurvive(forest.level, pos), "Vines need a supported face or strand above");
            BlockPos top = pos;
            int length = 1;
            while (forest.get(top.above()).is(Blocks.VINE)) { top = top.above(); length++; }
            helper.assertTrue(length <= 5, "Vine strands should stay short");
            boolean attached = false;
            for (var face : net.minecraft.core.Direction.Plane.HORIZONTAL)
                if (state.getValue(net.minecraft.world.level.block.VineBlock.getPropertyForFace(face))
                        && forest.get(top.relative(face)).is(net.minecraft.tags.BlockTags.LEAVES)) attached = true;
            helper.assertTrue(attached, "Each vine strand needs a real canopy attachment");
        });
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void loweringTerrainClearsVeinOresAndVines(GameTestHelper helper) {
        Terrain basin = new Terrain(helper.getLevel(), "tropical_basin", 105, Blocks.GRASS_BLOCK);
        var debris = java.util.List.of(Blocks.COPPER_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.VINE, Blocks.PUMPKIN);
        for (int i = 0; i < debris.size(); i++) basin.blocks.put(new BlockPos(6 + i, 101, 8), debris.get(i).defaultBlockState());
        BlockPos deepOre = new BlockPos(8, 50, 8);
        basin.blocks.put(deepOre, Blocks.DIAMOND_ORE.defaultBlockState());
        basin.place(true, 7);
        for (int i = 0; i < debris.size(); i++) helper.assertTrue(basin.get(new BlockPos(6 + i, 101, 8)).isAir(), "Lowered terrain must not leave floating " + debris.get(i));
        helper.assertTrue(basin.get(deepOre).is(Blocks.DIAMOND_ORE), "Underground ores must remain available");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void pillarsHaveContinuousSupportedStone(GameTestHelper helper) {
        for (String theme : java.util.List.of("cypress_fields", "marble_cliffs")) for (int seed = 0; seed < 48; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 85, Blocks.GRASS_BLOCK, seed, 0);
            new com.haugen.redux.worldgen.StonePillarFeature().place(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.INSTANCE,
                    terrain.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), new BlockPos(8, 85, 8));
            terrain.blocks.forEach((pos, state) -> {
                if (pos.getY() >= 85) helper.assertTrue(!terrain.get(pos.below()).isAir(), "Pillar blocks need continuous support: " + pos);
            });
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void generatedUndergrowthStartsLightUpdates(GameTestHelper helper) {
        Terrain forest = new Terrain(helper.getLevel(), "ancient_forest", 85, Blocks.PODZOL);
        forest.place(false, 12);
        long plants = forest.blocks.entrySet().stream().filter(entry -> entry.getValue().hasProperty(NocturnalPlants.LIT)).count();
        helper.assertTrue(plants > 50, "Forest needs luminous undergrowth");
        forest.blocks.forEach((pos, state) -> {
            if (!state.hasProperty(NocturnalPlants.LIT)) return;
            helper.assertTrue(state.isRandomlyTicking() && forest.scheduled.contains(pos), "Generated plants need scheduled and fallback light updates");
            helper.assertTrue(state.getValue(NocturnalPlants.LIT) == helper.getLevel().isNight(), "Generated light must match world time immediately");
        });
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bambooFloorsMixPeatMudAndGrass(GameTestHelper helper) {
        long submerged = 0, peat = 0, mud = 0, grass = 0;
        for (long seed : new long[]{1, 1234, -2026}) for (int x0 : new int[]{-16, 0, 16}) for (int z0 : new int[]{-16, 0, 16}) {
            Terrain terrain = new Terrain(helper.getLevel(), "bamboo_wetlands", 85, Blocks.GRASS_BLOCK, seed, 0);
            terrain.placeAt(true, 7, x0, z0);
            for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
                BlockPos top = new BlockPos(x, terrain.surface(x, z) - 1, z);
                BlockState cover = terrain.get(top);
                helper.assertTrue(cover.is(ThemedBlocks.PEAT_MUD) || cover.is(Blocks.MUD) || cover.is(Blocks.GRASS_BLOCK), "Wetland floors need peat, mud or grass");
                if (cover.is(ThemedBlocks.PEAT_MUD)) peat++;
                if (cover.is(Blocks.MUD)) mud++;
                if (cover.is(Blocks.GRASS_BLOCK)) {
                    grass++;
                    helper.assertTrue(!terrain.get(top.above()).is(Blocks.WATER), "Grass belongs on dry hummocks");
                }
                if (terrain.get(top.above()).is(Blocks.WATER)) submerged++;
            }
        }
        helper.assertTrue(submerged > 100, "Wetlands need flooded bamboo floors");
        helper.assertTrue(peat > 0 && mud > 0 && grass > 0, "Wetlands need all three surface materials: peat=" + peat + " mud=" + mud + " grass=" + grass);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void marbleCliffsHaveGrassOverDirtOverStone(GameTestHelper helper) {
        for (String theme : java.util.List.of("marble_cliffs", "wooded_marble_cliffs")) for (int height : new int[]{75, 100, 120}) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, height, Blocks.STONE);
            terrain.place(true, 7);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                BlockPos top = new BlockPos(x, terrain.surface(x, z) - 1, z);
                helper.assertTrue(terrain.get(top).is(Blocks.GRASS_BLOCK), "Cliffs need a grass surface");
                BlockPos below = top.below();
                helper.assertTrue(terrain.get(below).is(Blocks.DIRT), "Cliff grass needs dirt below it");
                int dirt = 0;
                while (terrain.get(below).is(Blocks.DIRT)) { dirt++; below = below.below(); }
                helper.assertTrue(dirt <= 2, "Cliff soil must be only one or two dirt blocks thick");
                helper.assertTrue(terrain.get(below).is(Blocks.STONE), "Cliff dirt needs a stone horizon below it");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void goldenWildsHaveRegularOakGroves(GameTestHelper helper) {
        var trees = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id("golden_oaks")));
        long logs = 0;
        for (int seed = 0; seed < 12; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), "golden_wilds", 75, Blocks.GRASS_BLOCK);
            trees.placeWithBiomeCheck(terrain.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed * 341873128712L), new BlockPos(0, 75, 0));
            logs += terrain.count(Blocks.OAK_LOG);
        }
        helper.assertTrue(logs >= 100, "Golden Wilds should have several oaks per chunk, not occasional plains trees: logs=" + logs);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void woodedMarbleCliffsHaveDenseForestsAndNaturalPlacement(GameTestHelper helper) {
        var trees = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.PLACED_FEATURE, MinecraftRedux.id("wooded_marble_cliff_trees")));
        long logs = 0, leaves = 0;
        for (int seed = 0; seed < 8; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), "wooded_marble_cliffs", 82, Blocks.GRASS_BLOCK);
            terrain.place(true, seed);
            trees.placeWithBiomeCheck(terrain.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), new BlockPos(0, 82, 0));
            logs += terrain.count(Blocks.OAK_LOG) + terrain.count(Blocks.BIRCH_LOG);
            leaves += terrain.count(Blocks.OAK_LEAVES) + terrain.count(Blocks.BIRCH_LEAVES);
        }
        helper.assertTrue(logs > 250 && leaves > 1000, "Wooded cliffs need dense forest on their soil cap: logs=" + logs + " leaves=" + leaves);
        helper.assertTrue(com.haugen.redux.worldgen.ReduxBiomePlacement.select(Biomes.STONY_SHORE, 0.5F, 0.5F, 0.5F).equals(ReduxBiomes.WOODED_MARBLE_CLIFFS), "Humid warm shores must select wooded cliffs");
        helper.assertTrue(com.haugen.redux.worldgen.ReduxBiomePlacement.select(Biomes.STONY_SHORE, 0.5F, -0.5F, 0.5F).equals(ReduxBiomes.MARBLE_CLIFFS), "Dry warm shores must retain open cliffs");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void marbleCliffFootSlopesGentlyBeforeTheUpperFace(GameTestHelper helper) {
        for (String theme : java.util.List.of("marble_cliffs", "wooded_marble_cliffs")) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 65, Blocks.CALCITE);
            terrain.biomeBoundaryX = 16;
            terrain.place(true, 7);
            int foot = terrain.surface(13, 8), edge = terrain.surface(15, 8), inland = terrain.surface(3, 8);
            helper.assertTrue(foot > edge && foot - edge <= 3, "The bottom should rise in a short gentle apron");
            helper.assertTrue(inland - foot >= 5, "The upper cliff must remain pronounced above its foot");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tundraHasExposedDeepslateBasaltAndSupportedColorPatches(GameTestHelper helper) {
        long deepslate = 0, basalt = 0, bare = 0, yellow = 0, orange = 0, red = 0;
        long yellowShrubs = 0, orangeShrubs = 0, redShrubs = 0;
        for (int seed = 0; seed < 32; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), "tundra", 85, Blocks.GRASS_BLOCK, seed * 8675309L, 0);
            BlockPos cave = new BlockPos(8, 77, 8);
            terrain.blocks.put(cave, Blocks.AIR.defaultBlockState());
            terrain.place(true, seed);
            helper.assertTrue(terrain.get(cave).isAir(), "Uplifted rock must not seal cave air");
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                var top = terrain.get(new BlockPos(x, 84, z));
                if (top.is(Blocks.DEEPSLATE)) deepslate++;
                else if (top.is(Blocks.SMOOTH_BASALT)) basalt++;
                else helper.assertTrue(false, "Tundra must expose rock rather than soil: " + top);
            }
            terrain.placeTundraVegetation(seed * 341873128712L);
            yellow += terrain.count(ThemedBlocks.YELLOW_MOSS); orange += terrain.count(ThemedBlocks.ORANGE_MOSS); red += terrain.count(ThemedBlocks.RED_MOSS);
            yellowShrubs += terrain.count(ThemedBlocks.YELLOW_SHRUB); orangeShrubs += terrain.count(ThemedBlocks.ORANGE_SHRUB); redShrubs += terrain.count(ThemedBlocks.STUNTED_RED_SHRUB);
            terrain.blocks.forEach((pos, state) -> {
                if (state.is(ThemedBlocks.YELLOW_SHRUB) || state.is(ThemedBlocks.ORANGE_SHRUB) || state.is(ThemedBlocks.STUNTED_RED_SHRUB))
                    helper.assertTrue(state.canSurvive(terrain.level, pos), "Tundra shrubs need a supported moss patch");
            });
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                var top = terrain.get(new BlockPos(x, 84, z));
                if (top.is(Blocks.DEEPSLATE) || top.is(Blocks.SMOOTH_BASALT)) bare++;
            }
        }
        helper.assertTrue(deepslate > basalt && basalt > 256, "Deepslate should dominate coherent basalt outcrops");
        helper.assertTrue(bare > 32 * 128, "Moss patches must leave most of the rock exposed: bare=" + bare);
        helper.assertTrue(yellow > 0 && orange > 0 && red > 0 && yellowShrubs > 0 && orangeShrubs > 0 && redShrubs > 0,
                "All three moss and shrub colors must appear: moss=" + yellow + "/" + orange + "/" + red
                        + " shrubs=" + yellowShrubs + "/" + orangeShrubs + "/" + redShrubs);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void basaltIronVeinsReplaceOnlyBasaltAndHaveNormalIronDrops(GameTestHelper helper) {
        var level = helper.getLevel();
        for (int x = 2; x <= 14; x++) for (int y = 2; y <= 14; y++) for (int z = 2; z <= 14; z++)
            helper.setBlock(new BlockPos(x, y, z), x <= 5 ? Blocks.DEEPSLATE : Blocks.SMOOTH_BASALT);
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(MinecraftRedux.id("ores/basalt_iron_veins"));
        for (int seed = 0; seed < 8; seed++) feature.place(level, level.getChunkSource().getGenerator(),
                RandomSource.create(seed * 341873128712L), helper.absolutePos(new BlockPos(8, 8, 8)));
        int ore = 0;
        for (int x = 2; x <= 14; x++) for (int y = 2; y <= 14; y++) for (int z = 2; z <= 14; z++) {
            var state = level.getBlockState(helper.absolutePos(new BlockPos(x, y, z)));
            if (x <= 5) helper.assertTrue(state.is(Blocks.DEEPSLATE), "Basalt veins must leave deepslate intact");
            if (state.is(ThemedBlocks.SMOOTH_BASALT_IRON_ORE)) ore++;
        }
        helper.assertTrue(ore > 5, "Basalt must contain connected iron veins");
        var state = ThemedBlocks.SMOOTH_BASALT_IRON_ORE.defaultBlockState();
        var drops = Block.getDrops(state, level, helper.absolutePos(new BlockPos(8, 8, 8)), null, null, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Items.RAW_IRON), "Basalt iron should drop raw iron");
        var silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        var silkDrops = Block.getDrops(state, level, helper.absolutePos(new BlockPos(8, 8, 8)), null, null, silk);
        helper.assertTrue(silkDrops.size() == 1 && silkDrops.getFirst().is(ThemedBlocks.SMOOTH_BASALT_IRON_ORE.asItem()), "Silk Touch should collect basalt iron ore");
        helper.assertTrue(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state)
                        && !new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "Basalt iron requires at least a stone pickaxe");
        for (var type : java.util.List.of(net.minecraft.world.item.crafting.RecipeType.SMELTING, net.minecraft.world.item.crafting.RecipeType.BLASTING)) {
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(ThemedBlocks.SMOOTH_BASALT_IRON_ORE));
            helper.assertTrue(level.getRecipeManager().getAllRecipesFor(type).stream().anyMatch(recipe ->
                    recipe.value().matches(input, level) && recipe.value().getResultItem(level.registryAccess()).is(Items.IRON_INGOT)), "Collected basalt iron must smelt and blast into iron");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lichenWoodlandsHaveBroadLichenAndSparseSpruceAboveCaves(GameTestHelper helper) {
        long lichen = 0, logs = 0;
        for (int seed = 0; seed < 16; seed++) {
            Terrain woodland = new Terrain(helper.getLevel(), "lichen_woodlands", 85, Blocks.GRASS_BLOCK, seed * 8675309L, 0);
            woodland.caveBelow = true;
            woodland.place(true, seed);
            woodland.placeTundraVegetation(seed * 341873128712L);
            lichen += woodland.count(Blocks.GLOW_LICHEN); logs += woodland.count(Blocks.SPRUCE_LOG);
            int trunks = 0;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) if (woodland.get(new BlockPos(x, 85, z)).is(Blocks.SPRUCE_LOG)) trunks++;
            helper.assertTrue(trunks <= 1, "Woodlands should have at most one spruce attempt per chunk");
            woodland.blocks.forEach((pos, state) -> {
                if (state.is(Blocks.GLOW_LICHEN)) helper.assertTrue(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOWN)
                        && state.canSurvive(woodland.level, pos), "Surface lichen needs a supported floor face");
            });
        }
        helper.assertTrue(lichen > 16 * 40 && logs > 0, "Woodlands need broad lichen patches and occasional trees: lichen=" + lichen + " logs=" + logs);
        Terrain edge = new Terrain(helper.getLevel(), "lichen_woodlands", 85, Blocks.GRASS_BLOCK);
        edge.biomeBoundaryX = 8;
        var feature = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(MinecraftRedux.id("vegetation/lichen_carpet"));
        feature.placeWithBiomeCheck(edge.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(7), BlockPos.ZERO);
        helper.assertTrue(edge.blocks.keySet().stream().allMatch(pos -> pos.getX() < 8), "Lichen must respect the surface biome boundary");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tundraClimateHasWoodlandSkirtsAndWinsInEveryPreset(GameTestHelper helper) throws Exception {
        var all = net.minecraft.world.level.biome.Climate.Parameter.span(-1, 1);
        var cells = new java.util.ArrayList<com.mojang.datafixers.util.Pair<net.minecraft.world.level.biome.Climate.ParameterPoint,
                net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>>>();
        com.haugen.redux.worldgen.ReduxBiomePlacement.emit(cells::add, Biomes.TAIGA, all, all, all, all, all, 0);
        var surface = cells.stream().filter(cell -> cell.getFirst().depth().min() == 0).toList();
        int core = java.util.stream.IntStream.range(0, surface.size()).filter(i -> surface.get(i).getSecond().equals(ReduxBiomes.TUNDRA)).findFirst().orElseThrow();
        helper.assertTrue(core > 0 && core < surface.size() - 1 && surface.get(core - 1).getSecond().equals(ReduxBiomes.LICHEN_WOODLANDS)
                && surface.get(core + 1).getSecond().equals(ReduxBiomes.LICHEN_WOODLANDS), "Woodland climate belts must flank the tundra core");
        for (String preset : java.util.List.of("normal", "large_biomes", "amplified")) {
            try (var reader = helper.getLevel().getServer().getResourceManager().getResourceOrThrow(
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("worldgen/world_preset/" + preset + ".json")).openAsReader()) {
                var json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("dimensions")
                        .getAsJsonObject("minecraft:overworld").getAsJsonObject("generator").getAsJsonObject("biome_source");
                var source = (net.minecraft.world.level.biome.MultiNoiseBiomeSource) net.minecraft.world.level.biome.BiomeSource.CODEC
                        .parse(helper.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), json).getOrThrow();
                var found = new java.util.HashSet<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>>();
                for (var entry : json.getAsJsonArray("biomes")) {
                    var cell = entry.getAsJsonObject();
                    if (!cell.get("biome").getAsString().equals("minecraft-redux:tundra") && !cell.get("biome").getAsString().equals("minecraft-redux:lichen_woodlands")) continue;
                    var p = cell.getAsJsonObject("parameters");
                    var biome = source.getNoiseBiome(net.minecraft.world.level.biome.Climate.target(climateMidpoint(p, "temperature"), climateMidpoint(p, "humidity"),
                            climateMidpoint(p, "continentalness"), climateMidpoint(p, "erosion"), climateMidpoint(p, "depth"), climateMidpoint(p, "weirdness")));
                    found.add(biome.unwrapKey().orElseThrow());
                    if (found.contains(ReduxBiomes.TUNDRA) && found.contains(ReduxBiomes.LICHEN_WOODLANDS)) break;
                }
                helper.assertTrue(found.contains(ReduxBiomes.TUNDRA) && found.contains(ReduxBiomes.LICHEN_WOODLANDS), "Both cold biomes must win climate selection in " + preset);
            }
        }
        helper.succeed();
    }

    private static float climateMidpoint(com.google.gson.JsonObject parameters, String name) {
        var value = parameters.get(name);
        return value.isJsonArray() ? (value.getAsJsonArray().get(0).getAsFloat() + value.getAsJsonArray().get(1).getAsFloat()) / 2 : value.getAsFloat();
    }

    /** Bounded terrain executes the real feature code against actual block tags and worldgen registries. */
    private static final class Terrain {
        final ServerLevel server;
        final String theme;
        final int height;
        final Block ground;
        final long seed;
        final int slope;
        int biomeBoundaryX = Integer.MAX_VALUE;
        boolean caveBelow;
        final Map<BlockPos, BlockState> blocks = new HashMap<>();
        final java.util.Set<BlockPos> scheduled = new java.util.HashSet<>();
        final WorldGenLevel level;
        Terrain(ServerLevel server, String theme, int height, Block ground) {
            this(server, theme, height, ground, 1234, 0);
        }
        Terrain(ServerLevel server, String theme, int height, Block ground, long seed, int slope) {
            this.server = server; this.theme = theme; this.height = height; this.ground = ground;
            this.seed = seed; this.slope = slope;
            var manager = new net.minecraft.world.level.biome.BiomeManager((x, y, z) ->
                    server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ReduxBiomes.byName(theme)), seed) {
                @Override public net.minecraft.world.level.biome.BiomeManager withDifferentSource(NoiseBiomeSource source) {
                    // This bounded world supplies its own biome field instead of the server's flat-world source.
                    return this;
                }
                @Override public net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> getBiome(BlockPos pos) {
                    return server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(
                            pos.getX() >= biomeBoundaryX ? Biomes.PLAINS : ReduxBiomes.byName(theme));
                }
            };
            level = (WorldGenLevel)Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class[]{WorldGenLevel.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getBiomeManager" -> manager;
                case "getBlockState" -> get((BlockPos)args[0]);
                case "getFluidState" -> get((BlockPos)args[0]).getFluidState();
                case "isEmptyBlock" -> get((BlockPos)args[0]).isAir();
                case "scheduleTick" -> { scheduled.add(((BlockPos)args[0]).immutable()); yield null; }
                case "setBlock", "removeBlock", "destroyBlock" -> {
                    BlockPos p = ((BlockPos)args[0]).immutable();
                    if (Math.abs(p.getX()) > 32 || Math.abs(p.getZ()) > 32 || p.getY() < -64 || p.getY() >= 320) throw new AssertionError("Unbounded feature write: " + p);
                    blocks.put(p, args[1] instanceof BlockState s ? s : Blocks.AIR.defaultBlockState()); yield true;
                }
                case "getHeightmapPos" -> { BlockPos p = (BlockPos)args[1]; yield new BlockPos(p.getX(), surface(p.getX(), p.getZ()), p.getZ()); }
                case "getHeight" -> args == null || args.length == 0 ? 384 : surface((int)args[1], (int)args[2]);
                case "getBiome" -> server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(
                        caveBelow && ((BlockPos)args[0]).getY() < 40 ? Biomes.DRIPSTONE_CAVES
                                : ((BlockPos)args[0]).getX() >= biomeBoundaryX ? Biomes.PLAINS : ReduxBiomes.byName(theme));
                case "registryAccess" -> server.registryAccess();
                case "getLevel" -> server;
                case "getSeed" -> seed;
                case "getRandom" -> RandomSource.create(1234);
                case "getMinBuildHeight" -> -64;
                case "getMaxBuildHeight" -> 320;
                case "getSeaLevel" -> 63;
                case "getMaxLocalRawBrightness", "getRawBrightness", "getBrightness" -> 15;
                case "isStateAtPosition" -> ((java.util.function.Predicate<BlockState>)args[1]).test(get((BlockPos)args[0]));
                case "isFluidAtPosition" -> ((java.util.function.Predicate<net.minecraft.world.level.material.FluidState>)args[1]).test(get((BlockPos)args[0]).getFluidState());
                case "isClientSide" -> false;
                case "ensureCanWrite", "hasChunk", "hasChunkAt", "isAreaLoaded" -> true;
                case "toString" -> "Themed test terrain";
                default -> {
                    if (method.getReturnType() == boolean.class) yield false;
                    if (method.getReturnType() == int.class) yield 0;
                    yield null;
                }
            });
        }
        BlockState get(BlockPos p) {
            int original = height + (slope == 0 ? 0 : Math.floorDiv(p.getX(), slope));
            return blocks.getOrDefault(p, p.getY() == original - 1 ? ground.defaultBlockState() : p.getY() < original - 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        int surface(int x, int z) { for (int y = 250; y >= -64; y--) { BlockState s = get(new BlockPos(x, y, z)); if (!s.isAir() && s.getFluidState().isEmpty()) return y + 1; } return -64; }
        long count(Block block) { return blocks.values().stream().filter(s -> s.is(block)).count(); }
        void placeTundraVegetation(long seed) {
            var biome = server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ReduxBiomes.byName(theme)).value();
            for (var placed : biome.getGenerationSettings().features().get(9)) {
                if (placed.unwrapKey().orElseThrow().location().toString().startsWith("minecraft-redux:vegetation/"))
                    placed.value().placeWithBiomeCheck(level, server.getChunkSource().getGenerator(), RandomSource.create(seed++), BlockPos.ZERO);
            }
        }
        void place(boolean terrain, long seed) { placeAt(terrain, seed, 0, 0); }
        void placePools(long seed) { placeComponents(LandscapeFeature.Stage.POOLS, seed, 0, 0); }
        void placeAt(boolean terrain, long seed, int x, int z) { placeComponents(terrain ? LandscapeFeature.Stage.TERRAIN : LandscapeFeature.Stage.VEGETATION, seed, x, z); }
        void placeComponents(LandscapeFeature.Stage stage, long seed, int x, int z) {
            var biome = server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ReduxBiomes.byName(theme)).value();
            for (var step : biome.getGenerationSettings().features()) for (var placed : step) {
                var feature = placed.value().feature().value();
                if (feature.config() instanceof LandscapeFeature.Config config && config.component().stage == stage)
                    placed.value().placeWithBiomeCheck(level, server.getChunkSource().getGenerator(), RandomSource.create(seed++), new BlockPos(x, height, z));
                else if (stage == LandscapeFeature.Stage.VEGETATION
                        && (feature.feature() == net.minecraft.world.level.levelgen.feature.Feature.RANDOM_PATCH
                        || feature.feature() == net.minecraft.world.level.levelgen.feature.Feature.FLOWER))
                    placed.value().placeWithBiomeCheck(level, server.getChunkSource().getGenerator(), RandomSource.create(seed++), new BlockPos(x, height, z));
            }
        }
    }
}
