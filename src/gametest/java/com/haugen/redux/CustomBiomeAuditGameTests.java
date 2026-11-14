package com.haugen.redux;

import com.google.gson.GsonBuilder;
import com.haugen.redux.content.biome.BiomeCatalog;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Actual chunk generation, not just biome registration or successful feature decoding. */
public class CustomBiomeAuditGameTests implements FabricGameTest {
    private static final long[] SEEDS = {1, 8675309, -2026};
    private record Observation(long seed, int x, int z, int minimum, int maximum, int raised, int lowered,
                               int logs, int leaves, int plants, int water, int unsupported,
                               Map<String, Integer> surface, Map<String, Integer> blocks, Map<String, Integer> invalidPlants) {}

    @GameTest(template = EMPTY_STRUCTURE, batch = "biome_natural_selection", timeoutTicks = 1200)
    public void allCustomBiomesAreNaturallyReachable(GameTestHelper helper) throws Exception {
        var registries = helper.getLevel().registryAccess();
        var generator = (NoiseBasedChunkGenerator) registries.registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL).createWorldDimensions().overworld();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(
                ResourceKey.create(Registries.NOISE_SETTINGS, MinecraftRedux.id("continents_overworld")));
        Map<String, String> reports = new TreeMap<>();
        Set<String> witnessed = new HashSet<>();
        for (var id : BiomeCatalog.entries().keySet()) helper.assertTrue(generator.getBiomeSource().possibleBiomes().stream()
                .anyMatch(biome -> biome.is(id)), "Custom biome missing from the natural palette: " + id);
        for (long seed : SEEDS) {
            var state = net.minecraft.world.level.levelgen.RandomState.create(settings,
                    registries.lookupOrThrow(Registries.NOISE), seed);
            var source = (net.minecraft.world.level.biome.MultiNoiseBiomeSource) generator.getBiomeSource();
            var model = com.haugen.redux.worldgen.continent.ContinentalDensity.model(state);
            Set<String> missing = new HashSet<>();
            BiomeCatalog.entries().keySet().forEach(id -> missing.add(id.getPath()));
            Map<String, BlockPos> found = new TreeMap<>();
            for (int ring = 0; ring <= 400 && !missing.isEmpty(); ring++)
                for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    int x = dx * 256, z = dz * 256;
                    var geography = model.sample(x, z);
                    if (missing.stream().anyMatch(name -> !name.startsWith("cave/"))) {
                        var point = state.sampler().sample(x >> 2, 24, z >> 2);
                        var surface = new net.minecraft.world.level.biome.Climate.TargetPoint(point.temperature(), point.humidity(),
                                point.continentalness(), point.erosion(), 0, point.weirdness());
                        String name = source.getNoiseBiome(surface).unwrapKey().orElseThrow().location().getPath();
                        boolean island = name.equals("mirage_isles") || name.equals("warped_mesa");
                        if (missing.contains(name) && !name.startsWith("cave/") && (!island || generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                                net.minecraft.world.level.LevelHeightAccessor.create(-64, 384), state) > 65)) {
                            missing.remove(name); found.put(name, new BlockPos(x, 96, z));
                        }
                    }
                    if (geography.continentalness() > 0.1 && missing.stream().anyMatch(name -> name.startsWith("cave/"))) {
                        for (int y = -48; y <= 48; y += 16) {
                            String name = source.getNoiseBiome(x >> 2, y >> 2, z >> 2, state.sampler()).unwrapKey().orElseThrow().location().getPath();
                            if (!missing.contains(name)) continue;
                            var column = generator.getBaseColumn(x, z, net.minecraft.world.level.LevelHeightAccessor.create(-64, 384), state);
                            if (!column.getBlock(y).isAir()) continue;
                            missing.remove(name); found.put(name, new BlockPos(x, y, z));
                        }
                    }
                }
            helper.assertTrue(missing.stream().noneMatch(name -> name.startsWith("cave/")), "Unreachable natural caves for seed " + seed + ": " + missing);
            // Rare optional island biomes may be absent from a bounded area of an individual seed.
            witnessed.addAll(found.keySet());
            if (!missing.isEmpty()) reports.put(seed + ":outside_search_area", missing.toString());
            for (var entry : found.entrySet()) {
                reports.put(seed + ":" + entry.getKey(), entry.getValue().toShortString());
                MinecraftRedux.LOGGER.info("Natural biome {} seed={} at {}", entry.getKey(), seed, entry.getValue());
            }
            // Verify the real mixed biome source paints the repaired cave walls, not just FixedBiomeSource fixtures.
            if (seed == SEEDS[0]) try (var level = world(helper, generator, seed)) {
                for (var entry : found.entrySet()) {
                    if (!entry.getKey().startsWith("cave/") && !entry.getKey().equals("mirage_isles") && !entry.getKey().equals("warped_mesa")) continue;
                    var origin = new ChunkPos(entry.getValue());
                    int signature = 0;
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunk(origin.x + dx, origin.z + dz);
                    for (int x = origin.getMinBlockX() - 16; x <= origin.getMaxBlockX() + 16; x++)
                        for (int z = origin.getMinBlockZ() - 16; z <= origin.getMaxBlockZ() + 16; z++)
                            for (int y = -48; y < 160; y++) {
                                var pos = new BlockPos(x, y, z);
                                if (!level.getBiome(pos).is(MinecraftRedux.id(entry.getKey()))) continue;
                                var block = level.getBlockState(pos);
                                boolean matches = switch (entry.getKey()) {
                                    case "cave/crystal_caves" -> block.is(Blocks.AMETHYST_BLOCK);
                                    case "cave/ice_caves" -> block.is(Blocks.PACKED_ICE) || block.is(Blocks.BLUE_ICE);
                                    case "cave/desert_caves" -> block.is(Blocks.SANDSTONE) || block.is(Blocks.SMOOTH_SANDSTONE);
                                    case "cave/fungal_caves", "cave/underground_jungle" -> block.is(Blocks.MOSS_BLOCK);
                                    case "cave/thermal_caves" -> block.is(Blocks.BLACKSTONE);
                                    case "cave/tuff_caves" -> block.is(Blocks.TUFF);
                                    case "cave/frostfire_caves" -> block.is(Blocks.SCULK) || block.is(Blocks.BLUE_ICE);
                                    case "cave/deep_caves" -> block.is(Blocks.DEEPSLATE);
                                    case "mirage_isles" -> block.is(net.minecraft.tags.BlockTags.LOGS);
                                    case "warped_mesa" -> block.is(Blocks.CYAN_TERRACOTTA) || block.is(Blocks.BLUE_TERRACOTTA);
                                    default -> false;
                                };
                                if (matches) signature++;
                            }
                    helper.assertTrue(signature > 0, "Natural " + entry.getKey() + " has no identifying blocks at " + entry.getValue());
                    MinecraftRedux.LOGGER.info("Natural biome {}: {} identifying blocks", entry.getKey(), signature);
                }
            }
        }
        var absent = BiomeCatalog.entries().keySet().stream().map(id -> id.getPath()).filter(name -> !witnessed.contains(name)).toList();
        helper.assertTrue(absent.isEmpty(), "Custom biomes never appeared in natural geography: " + absent);
        Files.createDirectories(reportFolder());
        Files.writeString(reportFolder().resolve("natural-selection.json"), new GsonBuilder().setPrettyPrinting().create().toJson(reports));
        helper.succeed();
    }

    @GameTestGenerator
    public Collection<TestFunction> biomes() {
        var tests = new ArrayList<TestFunction>();
        for (var id : BiomeCatalog.entries().keySet()) {
            String name = id.getPath(), slug = name.replace('/', '_');
            String filter = System.getProperty("redux.biomeAudit.filter", "");
            if (!filter.isEmpty() && !Arrays.asList(filter.split(",")).contains(name)) continue;
            tests.add(new TestFunction("biome_audit_" + slug, "custombiomeaudit." + slug, EMPTY_STRUCTURE, 1200, 1, true, helper -> {
                try { audit(helper, name); }
                catch (Exception exception) { throw new RuntimeException("Biome audit failed for " + name, exception); }
            }));
        }
        return tests;
    }

    private static void audit(GameTestHelper helper, String name) throws Exception {
        var observations = new ArrayList<Observation>();
        for (long seed : SEEDS) {
            var registries = helper.getLevel().registryAccess();
            var biome = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, MinecraftRedux.id(name)));
            var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(
                    ResourceKey.create(Registries.NOISE_SETTINGS, MinecraftRedux.id("continents_overworld")));
            var generator = new NoiseBasedChunkGenerator(new FixedBiomeSource(biome), settings);
            try (var world = world(helper, generator, seed)) {
                var origin = findTerrain(world, generator, name);
                var observation = observe(world, generator, origin, seed, name.startsWith("cave/"));
                observations.add(observation);
                MinecraftRedux.LOGGER.info("Biome audit {} seed={}: surface={}, logs={}, plants={}, relief={}, uplift={}, unsupported={}",
                        name, seed, observation.surface(), observation.logs(), observation.plants(),
                        observation.maximum() - observation.minimum(), observation.raised(), observation.unsupported());
            }
        }
        var report = new com.google.gson.JsonObject();
        report.addProperty("biome", name);
        report.add("observations", new GsonBuilder().create().toJsonTree(observations));
        Path folder = reportFolder();
        Files.createDirectories(folder);
        Files.writeString(folder.resolve(name.replace('/', '_') + ".json"), new GsonBuilder().setPrettyPrinting().create().toJson(report));
        helper.assertTrue(observations.stream().allMatch(sample -> !sample.surface().isEmpty()), "Biome generated no terrain: " + name);
        helper.assertTrue(observations.stream().allMatch(sample -> sample.unsupported() == 0), "Biome generated unsupported plants: " + name);
        verifyIdentity(helper, name, observations);
        helper.succeed();
    }

    /** Require actual identifying blocks, rather than merely a decoded feature in the biome's list. */
    private static void verifyIdentity(GameTestHelper helper, String name, List<Observation> observations) {
        Map<String, Integer> blocks = new HashMap<>();
        observations.forEach(sample -> sample.blocks().forEach((id, count) -> blocks.merge(id, count, Integer::sum)));
        String[][] signatures = switch (name) {
            case "alpine_massif" -> groups("minecraft-redux:scree", "packed_ice", "powder_snow");
            case "alpine_meadows" -> groups("grass_block", "spruce_log", "dandelion,poppy,allium,azure_bluet,oxeye_daisy,cornflower");
            case "ancient_forest" -> groups("minecraft-redux:luminous_moss", "oak_log", "moss_block");
            case "ancient_sands" -> groups("sand", "sandstone");
            case "bamboo_wetlands" -> groups("minecraft-redux:peat_mud", "bamboo", "water");
            case "basalt_cliffs" -> groups("basalt", "smooth_basalt");
            case "birch_taiga" -> groups("birch_log", "birch_leaves");
            case "brushland" -> groups("oak_leaves", "short_grass,tall_grass");
            case "calanchi" -> groups("clay", "minecraft-redux:limestone", "oak_log,minecraft-redux:cypress_log", "water");
            case "cave/crystal_caves" -> groups("amethyst_block", "budding_amethyst", "amethyst_cluster,large_amethyst_bud");
            case "cave/deep_caves" -> groups("deepslate", "deepslate_diamond_ore");
            case "cave/desert_caves" -> groups("sandstone", "dead_bush");
            case "cave/frostfire_caves" -> groups("blue_ice", "sculk", "soul_fire");
            case "cave/fungal_caves" -> groups("moss_block", "hanging_roots", "vine");
            case "cave/ice_caves" -> groups("blue_ice", "packed_ice", "ice");
            case "cave/thermal_caves" -> groups("blackstone", "smooth_basalt", "magma_block", "clay", "water");
            case "cave/tuff_caves" -> groups("tuff");
            case "cave/underground_jungle" -> groups("moss_block", "mud", "cave_vines", "big_dripleaf,small_dripleaf");
            case "charred_forest" -> groups("minecraft-redux:charred_wood", "minecraft-redux:ash", "coarse_dirt");
            case "cypress_fields" -> groups("minecraft-redux:cypress_log", "minecraft-redux:cypress_leaves");
            case "desert_oasis", "sandstone_valley" -> groups("sandstone", "jungle_log", "moss_block", "water");
            case "desert_spires" -> groups("sandstone", "calcite");
            case "emerald_peaks" -> groups("deepslate_emerald_ore", "snow,snow_block");
            case "forested_highlands" -> groups("spruce_log", "spruce_leaves");
            case "frozen_cliffs", "glacial_chasm" -> groups("packed_ice", "blue_ice");
            case "golden_wilds" -> groups("oak_log", "minecraft-redux:golden_grass");
            case "grapevine_fields" -> groups("minecraft-redux:cypress_log", "minecraft-redux:golden_grass", "minecraft-redux:lavender");
            case "haze_mountain" -> groups("oak_log,spruce_log,birch_log", "tuff");
            case "lavender_forest", "lavender_valley" -> groups("minecraft-redux:lavender", "spruce_log,birch_log,jungle_log");
            case "lichen_woodlands" -> groups("spruce_log", "glow_lichen");
            case "marble_cliffs" -> groups("minecraft-redux:marble", "minecraft-redux:blue_grotto_flower");
            case "wooded_marble_cliffs" -> groups("minecraft-redux:marble", "oak_log,birch_log", "minecraft-redux:blue_grotto_flower");
            case "marsh" -> groups("mud", "small_dripleaf", "water");
            case "mirage_isles" -> groups("spruce_log", "red_mushroom_block,brown_mushroom_block", "mushroom_stem");
            case "moonlight_grove", "moonlight_valley" -> groups("oak_log,spruce_log", "blue_orchid", "small_amethyst_bud,medium_amethyst_bud,large_amethyst_bud");
            case "painted_mountains" -> groups("red_terracotta", "purple_terracotta,blue_terracotta", "yellow_terracotta");
            case "petrified_badlands" -> groups("minecraft-redux:charred_wood", "minecraft-redux:ash", "terracotta");
            case "rocky_mountains" -> groups("cobbled_deepslate", "tuff", "snow,snow_block");
            case "rocky_shrubland" -> groups("spruce_log", "spruce_leaves", "short_grass");
            case "scorched_dunes" -> groups("red_sand", "red_sandstone", "cactus");
            case "shrubland" -> groups("oak_log", "oak_leaves", "short_grass");
            case "stony_spires" -> groups("dripstone_block", "moss_block", "oak_log");
            case "temperate_highlands" -> groups("birch_log", "oak_leaves,spruce_leaves,birch_leaves");
            case "tropical_basin" -> groups("jungle_log", "vine", "smooth_basalt", "water");
            case "tundra" -> groups("minecraft-redux:yellow_moss", "minecraft-redux:orange_moss", "minecraft-redux:red_moss", "minecraft-redux:smooth_basalt_iron_ore");
            case "valley_clearing" -> groups("short_grass", "grass_block");
            case "warm_river" -> groups("water", "seagrass,tall_seagrass", "clay");
            case "warped_mesa" -> groups("cyan_terracotta", "blue_terracotta", "light_blue_terracotta");
            case "windswept_spires" -> groups("spruce_log", "spruce_leaves", "tuff");
            case "wintry_forest", "wintry_lowlands" -> groups("spruce_log", "snow", "snow_block");
            case "yellowstone" -> groups("minecraft-redux:steam_vent", "yellow_terracotta", "orange_terracotta", "water");
            default -> throw new AssertionError("Missing biome identity contract: " + name);
        };
        for (String[] group : signatures) {
            int count = Arrays.stream(group).mapToInt(id -> blocks.getOrDefault(id.contains(":") ? id : "minecraft:" + id, 0)).sum();
            helper.assertTrue(count > 0, name + " did not generate identifying blocks: " + Arrays.toString(group));
        }
        if (name.endsWith("spires") || name.equals("ancient_sands") || name.equals("scorched_dunes"))
            helper.assertTrue(observations.stream().mapToInt(Observation::raised).sum() > 0,
                name + " decorated hills but did not raise any spires");
        if (name.equals("emerald_peaks")) helper.assertTrue(blocks.getOrDefault("minecraft:deepslate_emerald_ore", 0) > 32,
                "Emerald geodes failed: only incidental vanilla emerald ore generated");
    }

    private static String[][] groups(String... groups) {
        return Arrays.stream(groups).map(group -> group.split(",")).toArray(String[][]::new);
    }

    private static ChunkPos findTerrain(ServerLevel world, NoiseBasedChunkGenerator generator, String name) {
        var state = world.getChunkSource().randomState();
        var model = com.haugen.redux.worldgen.continent.ContinentalDensity.model(state);
        boolean coast = name.contains("cliffs"), river = name.equals("warm_river");
        boolean mountain = name.contains("mountain") || name.contains("peaks") || name.contains("massif") || name.contains("spires");
        int minimum = coast ? 58 : river ? 55 : mountain ? 125 : 74;
        int maximum = coast ? 82 : river ? 64 : mountain ? 210 : 116;
        for (int ring = 0; ring <= 30; ring++) for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
            int x = dx * 192, z = dz * 192;
            var sample = model.sample(x, z);
            if (river && sample.riverDistance() > 24 || !coast && !river && sample.continentalness() < 0.12) continue;
            if (mountain && sample.mountains() < 0.35) continue;
            if (coast && (sample.continentalness() < -0.3 || sample.continentalness() > 0.1)) continue;
            int height = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, world, state);
            if (height >= minimum && height <= maximum) return new ChunkPos(x >> 4, z >> 4);
        }
        throw new AssertionError("No representative terrain fixture for " + name);
    }

    private static Observation observe(ServerLevel world, NoiseBasedChunkGenerator generator, ChunkPos origin, long seed, boolean cave) {
        Map<String, Integer> blocks = new TreeMap<>(), surface = new TreeMap<>(), invalidPlants = new TreeMap<>();
        int minimum = 320, maximum = -64, raised = 0, lowered = 0, logs = 0, leaves = 0, plants = 0, water = 0, unsupported = 0;
        Map<Long, Integer> before = new HashMap<>();
        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
            var chunk = world.getChunkSource().getChunk(origin.x + dx, origin.z + dz, ChunkStatus.NOISE, true);
            for (int x = 0; x < 16; x += 4) for (int z = 0; z < 16; z += 4)
                before.put(ChunkPos.asLong(chunk.getPos().getMinBlockX() + x, chunk.getPos().getMinBlockZ() + z),
                        chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) + 1);
        }
        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) world.getChunk(origin.x + dx, origin.z + dz);
        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
            var chunk = world.getChunk(origin.x + dx, origin.z + dz);
            for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++)
                for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos().getMaxBlockZ(); z++) {
                    int top = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), ground = world.getMinBuildHeight();
                    for (int y = top; y >= world.getMinBuildHeight(); y--) {
                        var pos = new BlockPos(x, y, z);
                        var state = chunk.getBlockState(pos);
                        if (state.isAir()) continue;
                        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                        boolean included = !cave || y < top - 12 && y > -56 && y < 64;
                        if (included) blocks.merge(id, 1, Integer::sum);
                        if (included && state.is(net.minecraft.tags.BlockTags.LOGS)) logs++;
                        if (included && state.is(net.minecraft.tags.BlockTags.LEAVES)) leaves++;
                        if (included && (state.getBlock() instanceof net.minecraft.world.level.block.BushBlock
                                || state.is(Blocks.BAMBOO) || state.is(Blocks.CACTUS)
                                || state.getBlock() instanceof net.minecraft.world.level.block.AmethystClusterBlock)) {
                            plants++;
                            if (!state.canSurvive(world, pos)) {
                                var below = world.getBlockState(pos.below());
                                boolean lightDependent = state.getBlock() instanceof net.minecraft.world.level.block.MushroomBlock
                                        && below.isSolidRender(world, pos.below());
                                if (!lightDependent) unsupported++;
                                invalidPlants.merge((lightDependent ? "light_sensitive:" : "unsupported:") + id + " on "
                                        + BuiltInRegistries.BLOCK.getKey(below.getBlock()), 1, Integer::sum);
                            }
                        }
                        if (state.is(Blocks.WATER) && y >= 50) water++;
                        if (ground == world.getMinBuildHeight() && geology(state)) { ground = y + 1; surface.merge(id, 1, Integer::sum); }
                    }
                    minimum = Math.min(minimum, ground); maximum = Math.max(maximum, ground);
                    var old = before.get(ChunkPos.asLong(x, z));
                    if (old != null) { if (ground > old + 8) raised++; if (ground < old - 8) lowered++; }
                }
        }
        return new Observation(seed, origin.getMinBlockX(), origin.getMinBlockZ(), minimum, maximum, raised, lowered,
                logs, leaves, plants, water, unsupported, surface, blocks, invalidPlants);
    }

    private static boolean geology(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || state.is(net.minecraft.tags.BlockTags.DIRT)
                || state.is(net.minecraft.tags.BlockTags.SAND) || state.is(net.minecraft.tags.BlockTags.TERRACOTTA)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.SANDSTONE) || state.is(Blocks.SMOOTH_SANDSTONE)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)
                || BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MinecraftRedux.MOD_ID)
                && !state.is(net.minecraft.tags.BlockTags.LEAVES) && !state.is(net.minecraft.tags.BlockTags.LOGS)
                && state.isSolid() && !(state.getBlock() instanceof net.minecraft.world.level.block.BushBlock);
    }

    private static Path reportFolder() {
        Path path = FabricLoader.getInstance().getGameDir().toAbsolutePath();
        while (path.getParent() != null && !Files.exists(path.resolve("build.gradle"))) path = path.getParent();
        return path.resolve("build/reports/biome-audit");
    }

    private static ServerLevel world(GameTestHelper helper, NoiseBasedChunkGenerator generator, long seed) throws Exception {
        var server = helper.getLevel().getServer();
        var storageField = Arrays.stream(MinecraftServer.class.getDeclaredFields())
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
                ResourceKey.create(Registries.DIMENSION, MinecraftRedux.id("biome_audit_" + UUID.randomUUID())),
                new LevelStem(helper.getLevel().dimensionTypeRegistration(), generator), progress, false,
                BiomeManager.obfuscateSeed(seed), List.of(), false, null) {
            @Override public long getSeed() { return seed; }
            @Override public void close() {
                server.tell(new net.minecraft.server.TickTask(server.getTickCount(), () -> {
                    try { super.close(); } catch (java.io.IOException exception) { throw new java.io.UncheckedIOException(exception); }
                }));
            }
        };
    }
}
