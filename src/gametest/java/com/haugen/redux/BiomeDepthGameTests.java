package com.haugen.redux;

import com.haugen.redux.content.biome.BiomeCatalog;
import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import com.haugen.redux.worldgen.continent.ContinentalClimate;
import com.haugen.redux.worldgen.continent.ContinentalDensity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.List;

public class BiomeDepthGameTests implements FabricGameTest {
    private static boolean cave(ResourceLocation id) {
        return id.getPath().startsWith("cave/") || id.getPath().equals("lush_caves")
                || id.getPath().equals("dripstone_caves") || id.getPath().equals("deep_dark");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "corrected_wetland_depth", timeoutTicks = 1200)
    public void loweredWetlandsKeepTheirBiomeAndDecorationFilters(GameTestHelper helper) throws Exception {
        var generator = (NoiseBasedChunkGenerator) helper.getLevel().registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        long[][] cases = {{-1845339229783804515L, 1016, 3312}, {1, -8064, 1152}, {8675309, 960, 960}};
        for (var example : cases) try (var world = CustomBiomeAuditGameTests.world(helper, generator, example[0])) {
            int x = (int) example[1], z = (int) example[2];
            var origin = new ChunkPos(x >> 4, z >> 4);
            var sampler = world.getChunkSource().randomState().sampler();
            var model = ContinentalDensity.model(world.getChunkSource().randomState());
            helper.assertTrue(model.exposedCaveStrength(x, z) == 0, "Regression fixture unexpectedly overlaps a deliberate discovery");
            var source = (MultiNoiseBiomeSource) generator.getBiomeSource();
            var surface = ContinentalClimate.seed(sampler).surface(source);
            var noise = world.getChunkSource().getChunk(origin.x, origin.z, ChunkStatus.NOISE, true);
            int original = noise.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15) + 1;
            var chunk = world.getChunkSource().getChunk(origin.x, origin.z, ChunkStatus.SURFACE, true);
            int shaped = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15) + 1;
            helper.assertTrue(original - shaped > 24, "Fixture no longer exercises a large terrain cut");
            helper.assertTrue(Math.abs(surface.predictedHeight(x >> 2, z >> 2) - shaped) <= 2,
                    "Climate and terrain use different landform targets: predicted=" + surface.predictedHeight(x >> 2, z >> 2) + " actual=" + shaped);
            int[] floors = new int[256];
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++)
                floors[dx * 16 + dz] = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, dx, dz) + 1;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) world.getChunk(origin.x + dx, origin.z + dz);
            int exposed = 0, rejectedFlowers = 0, underground = 0;
            var flowers = world.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(MinecraftRedux.id("swamp/orchid/flowers"));
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
                var pos = new BlockPos(origin.getMinBlockX() + dx, floors[dx * 16 + dz] + 1, origin.getMinBlockZ() + dz);
                var biome = world.getBiome(pos);
                if (cave(biome.unwrapKey().orElseThrow().location())) exposed++;
                if (!generator.getBiomeGenerationSettings(biome).hasFeature(flowers)) rejectedFlowers++;
                for (int down = 24; down <= 96; down += 16) {
                    var below = world.getBiome(pos.below(down));
                    if (cave(below.unwrapKey().orElseThrow().location())) { underground++; break; }
                }
            }
            MinecraftRedux.LOGGER.info("Corrected wetland seed={}: ground {} -> {}, surface caves={}, rejected flowers={}, cave columns below={}",
                    example[0], original, shaped, exposed, rejectedFlowers, underground);
            helper.assertTrue(exposed == 0, "Landscape cuts still exposed a whole cave biome: " + exposed);
            helper.assertTrue(rejectedFlowers == 0, "Surface biome filters still reject the wetland's flowers: " + rejectedFlowers);
            helper.assertTrue(underground > 128, "Correcting surface depth removed the underground cave layer");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "corrected_amplified_depth", timeoutTicks = 1200)
    public void amplifiedHeightCeilingDoesNotBecomeThermalCaves(GameTestHelper helper) throws Exception {
        var generator = (NoiseBasedChunkGenerator) helper.getLevel().registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.AMPLIFIED).createWorldDimensions().overworld();
        try (var world = CustomBiomeAuditGameTests.world(helper, generator, 1)) {
            var chunk = world.getChunk(16, -192);
            int caves = 0;
            for (int x = 256; x < 272; x++) for (int z = -3072; z < -3056; z++) {
                int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15) + 1;
                if (cave(world.getBiome(new BlockPos(x, y, z)).unwrapKey().orElseThrow().location())) caves++;
            }
            helper.assertTrue(caves == 0, "Amplified height clipping still paints cave biome onto a mountaintop: " + caves);
        }
        var normal = (NoiseBasedChunkGenerator) helper.getLevel().registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        try (var world = CustomBiomeAuditGameTests.world(helper, normal, 8675309)) {
            var model = ContinentalDensity.model(world.getChunkSource().randomState());
            helper.assertTrue(model.exposedCaveStrength(768, -2304) == 0, "Depth-zero regression overlaps a discovery");
            var chunk = world.getChunk(48, -144);
            int caves = 0;
            for (int x = 768; x < 784; x++) for (int z = -2304; z < -2288; z++) {
                int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15) + 1;
                if (cave(world.getBiome(new BlockPos(x, y, z)).unwrapKey().orElseThrow().location())) caves++;
            }
            helper.assertTrue(caves == 0, "Nearest climate box selects Lush Caves at depth zero: " + caves);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rare_exposed_caves", timeoutTicks = 1200)
    public void deliberateCaveDiscoveriesAreSparseAndActuallyDecorate(GameTestHelper helper) throws Exception {
        var registries = helper.getLevel().registryAccess();
        var generator = (NoiseBasedChunkGenerator) registries.registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        try (var world = CustomBiomeAuditGameTests.world(helper, generator, 1)) {
            var sampler = world.getChunkSource().randomState().sampler();
            var source = (MultiNoiseBiomeSource) generator.getBiomeSource();
            var seed = ContinentalClimate.seed(sampler);
            var surface = seed.surface(source);
            BlockPos found = null;
            ResourceLocation identity = null;
            int land = 0, exposed = 0;
            for (int gx = -128; gx <= 128; gx++) for (int gz = -128; gz <= 128; gz++) {
                int x = gx * 128, z = gz * 128;
                if (seed.model.sample(x, z).continentalness() <= 0.05) continue;
                land++;
                if (seed.model.exposedCaveStrength(x, z) < 0.7) continue;
                int height = surface.surfaceHeight(x >> 2, z >> 2);
                if (height <= 68) continue;
                var biome = source.getNoiseBiome(x >> 2, (height + 1) >> 2, z >> 2, sampler);
                var id = biome.unwrapKey().orElseThrow().location();
                if (!cave(id)) continue;
                exposed++;
                if (found == null && List.of("cave/ice_caves", "cave/crystal_caves", "cave/desert_caves").contains(id.getPath())) {
                    found = new BlockPos(x, height, z); identity = id;
                }
                helper.assertTrue(!cave(source.getNoiseBiome(x >> 2, (height + 24) >> 2, z >> 2, sampler)
                        .unwrapKey().orElseThrow().location()), "Deliberate cave biome extends indefinitely into the sky");
            }
            MinecraftRedux.LOGGER.info("Rare cave discovery survey: {} core samples in {} mainland samples, example {} {}", exposed, land, identity, found);
            helper.assertTrue(exposed > 0 && exposed < land / 200, "Exposed cave cores must remain rare: " + exposed + "/" + land);
            helper.assertTrue(found != null, "No custom cave discovery in the bounded sample");
            var origin = new ChunkPos(found);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) world.getChunk(origin.x + dx, origin.z + dz);
            int markers = 0;
            for (int x = origin.getMinBlockX(); x <= origin.getMaxBlockX(); x++)
                for (int z = origin.getMinBlockZ(); z <= origin.getMaxBlockZ(); z++)
                    for (int y = found.getY() - 8; y < found.getY() + 8; y++) {
                        var block = world.getBlockState(new BlockPos(x, y, z));
                        boolean marker = identity.getPath().endsWith("ice_caves") ? block.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)
                                || block.is(net.minecraft.world.level.block.Blocks.BLUE_ICE)
                                : identity.getPath().endsWith("crystal_caves") ? block.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)
                                : block.is(net.minecraft.world.level.block.Blocks.SANDSTONE);
                        if (marker && world.canSeeSky(new BlockPos(x, y + 1, z))) markers++;
                    }
            helper.assertTrue(markers > 32, "A rare exposed cave has no identifying surface treatment: " + identity + " " + markers);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "climate_noise_heights", timeoutTicks = 1200)
    public void cachedNoiseHeightsMatchVanillaAndIgnoreThreadOrder(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        for (var preset : List.of(WorldPresets.NORMAL, WorldPresets.LARGE_BIOMES, WorldPresets.AMPLIFIED)) {
            var generator = (NoiseBasedChunkGenerator) registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(preset)
                    .createWorldDimensions().overworld();
            var state = RandomState.create(generator.generatorSettings().value(), registries.lookupOrThrow(Registries.NOISE), 1);
            var source = (MultiNoiseBiomeSource) generator.getBiomeSource();
            var surface = ContinentalClimate.seed(state.sampler()).surface(source);
            var accessor = net.minecraft.world.level.LevelHeightAccessor.create(-64, 384);
            int[][] points = {{0, 0}, {-4, -4}, {12, 12}, {16, 16}, {-16, -20}, {1016, 3312}, {256, -3072}, {29999996, -29999996}};
            for (var point : points) {
                int actual = surface.noiseHeight(point[0] >> 2, point[1] >> 2);
                int expected = generator.getBaseHeight(point[0], point[1], Heightmap.Types.OCEAN_FLOOR_WG, accessor, state);
                helper.assertTrue(actual == expected, "Batched noise height differs from Minecraft: " + actual + " != " + expected);
            }
            var expected = java.util.Arrays.stream(points).map(point -> source.getNoiseBiome(point[0] >> 2, 24, point[1] >> 2, state.sampler())).toList();
            var tasks = java.util.stream.IntStream.range(0, 3).mapToObj(worker -> java.util.concurrent.CompletableFuture.runAsync(() -> {
                for (int i = points.length - 1; i >= 0; i--) if (!source.getNoiseBiome(points[i][0] >> 2, 24, points[i][1] >> 2, state.sampler()).equals(expected.get(i)))
                    throw new AssertionError("Climate cache changed with thread or sample order");
            })).toArray(java.util.concurrent.CompletableFuture[]::new);
            java.util.concurrent.CompletableFuture.allOf(tasks).join();
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void retiredBiomesAndExclusiveResourcesAreUnavailable(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var policy = ReduxWorldgenRemovalPolicy.INSTANCE;
        for (String name : List.of("shrubland", "golden_wilds", "petrified_badlands", "charred_forest")) {
            var id = MinecraftRedux.id(name);
            helper.assertTrue(!BiomeCatalog.entries().containsKey(id) && policy.biomes().containsKey(id), "Biome is still active: " + id);
            helper.assertTrue(registries.registryOrThrow(Registries.BIOME).containsKey(id), "Old saves lost their compatibility biome ID: " + id);
        }
        for (String name : List.of("ash", "charred_wood")) {
            var block = BuiltInRegistries.BLOCK.get(MinecraftRedux.id(name));
            helper.assertTrue(ReduxContentRemovalPolicy.INSTANCE.removesBlock(block), "Retired block remains in gameplay: " + name);
        }
        for (String name : List.of("vegetation/ash_layers", "vegetation/charred_trunks", "vegetation/exposed_fossil", "vegetation/petrified_trunks"))
            helper.assertTrue(!registries.registryOrThrow(Registries.PLACED_FEATURE).containsKey(MinecraftRedux.id(name)), "Exclusive feature retained: " + name);
        for (String name : List.of("golden_grass_patch", "shrubland/bushes", "shrubland/small_trees", "shrubland/cone_trees", "vegetation/clearing_boulders"))
            helper.assertTrue(registries.registryOrThrow(Registries.PLACED_FEATURE).containsKey(MinecraftRedux.id(name)), "Shared feature removed: " + name);
        helper.succeed();
    }
}
