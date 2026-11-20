package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.plant.BiomePlants;
import com.haugen.redux.worldgen.LandscapeFeature;
import com.haugen.redux.worldgen.ShrublandFeatures;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Runs actual feature placement on bounded flat test terrain, including vanilla tree features. */
final class ReduxGrapevineValidation {
	static void verify(ResourceManager resources, RegistryAccess registries) {
		verifyClimate(registries);
		var tags = new TagLoader<Holder<Block>>(BuiltInRegistries.BLOCK::getHolder, "tags/block")
				.loadAndBuild(resources);
		BuiltInRegistries.BLOCK.bindTags(tags.entrySet().stream().collect(Collectors.toMap(
				entry -> TagKey.create(Registries.BLOCK, entry.getKey()), entry -> List.copyOf(entry.getValue()))));
        verifyReusableFlowers(registries);

		long grass = 0, bushes = 0, lavender = 0, cacti = 0, rocks = 0, terracotta = 0, sandstone = 0, dryTrees = 0, wetTrees = 0;
		long cypresses = 0;
        var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(
                new net.minecraft.world.level.biome.FixedBiomeSource(registries.registryOrThrow(Registries.BIOME)
                        .getHolderOrThrow(ReduxBiomes.GRAPEVINE_FIELDS)),
                registries.registryOrThrow(Registries.NOISE_SETTINGS)
                        .getHolderOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD));
		for (int index = 0; index < 96; index++) {
			var dry = new Terrain(registries, false, index);
			var wet = new Terrain(registries, true, index);
            placeComponents(registries, dry, index, generator);
            placeComponents(registries, wet, index, generator);
			grass += dry.count(BiomePlants.GOLDEN_GRASS);
			bushes += dry.count(Blocks.OAK_LEAVES);
			lavender += dry.count(BiomePlants.LAVENDER);
			cypresses += dry.count(com.haugen.redux.content.wood.WoodContent.CYPRESS.log) + wet.count(com.haugen.redux.content.wood.WoodContent.CYPRESS.log);
			cacti += dry.count(Blocks.CACTUS);
			rocks += dry.count(Blocks.STONE);
			terracotta += dry.count(Blocks.TERRACOTTA);
			sandstone += dry.count(Blocks.SANDSTONE);
			dryTrees += dry.tallLogs();
			wetTrees += wet.tallLogs();
			dry.verifyPlants();
			wet.verifyPlants();
			dry.verifyDryPatch();
			wet.verifyDryPatch();
		}
		if (grass < 1000 || bushes < 1000 || lavender == 0 || cacti == 0 || rocks == 0 || terracotta == 0 || sandstone == 0
				|| cypresses == 0
				|| wetTrees < dryTrees + 100
				|| dryTrees != 0) {
			throw new IllegalStateException("Grapevine vegetation coverage failed: grass=" + grass + " bushes=" + bushes + " cacti=" + cacti + " rocks=" + rocks
					+ " dry/wet logs=" + dryTrees + "/" + wetTrees);
		}
		MinecraftRedux.LOGGER.info("Validated 192 Grapevine Fields feature placements: {} grass plants, {} bush leaves, {} lavender, {} cactus blocks, {} rocks, dry/wet tree logs={}/{}",
				grass, bushes, lavender, cacti, rocks, dryTrees, wetTrees);
		MinecraftRedux.LOGGER.info("Validated warm terrain accents: {} terracotta and {} sandstone blocks", terracotta, sandstone);
		var dry = new Terrain(registries, false, 0);
		dry.blocks.put(new BlockPos(8, 50, 8), Blocks.WATER.defaultBlockState());
		if (ShrublandFeatures.hasSurfaceWater(dry.level, new BlockPos(8, 64, 8))) {
			throw new IllegalStateException("Underground water incorrectly attracts surface woodland");
		}
	}

    private static void verifyReusableFlowers(RegistryAccess registries) {
        var lavender = registries.registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(MinecraftRedux.id("vegetation/lavender"));
        for (String biome : List.of("lavender_forest", "lavender_valley")) {
            var terrain = new Terrain(registries, false, 0);
            terrain.biomeKey = net.minecraft.resources.ResourceKey.create(Registries.BIOME, MinecraftRedux.id(biome));
            lavender.place(terrain.level, null, RandomSource.create(8675309), terrain.origin);
            if (terrain.count(BiomePlants.LAVENDER) < 5 || terrain.blocks.values().stream().anyMatch(state -> !state.is(BiomePlants.LAVENDER)))
                throw new IllegalStateException("Standalone lavender failed or placed unrelated decorations in " + biome);
            terrain.verifyPlants();
        }
        var edge = new Terrain(registries, false, 0);
        edge.biomeKey = net.minecraft.resources.ResourceKey.create(Registries.BIOME, MinecraftRedux.id("lavender_valley"));
        edge.biomeBoundaryX = 8;
        lavender.place(edge.level, null, RandomSource.create(8675309), edge.origin);
        if (edge.count(BiomePlants.LAVENDER) == 0 || edge.blocks.keySet().stream().anyMatch(pos -> pos.getX() >= 8))
            throw new IllegalStateException("Reusable flowers must respect each surface column's biome feature list");
        var excluded = new Terrain(registries, false, 0);
        lavender.place(excluded.level, null, RandomSource.create(8675309), excluded.origin);
        if (!excluded.blocks.isEmpty()) throw new IllegalStateException("Unlisted lavender must not leak into Grapevine Fields");
        var shrubs = new Terrain(registries, false, 0);
        registries.registryOrThrow(Registries.CONFIGURED_FEATURE).get(MinecraftRedux.id("vegetation/shrub_swaths"))
                .place(shrubs.level, null, RandomSource.create(8675309), shrubs.origin);
        if (shrubs.count(Blocks.OAK_LEAVES) == 0 || shrubs.count(BiomePlants.LAVENDER) != 0
                || shrubs.count(BiomePlants.GOLDEN_GRASS) != 0 || shrubs.count(Blocks.SAND) != 0)
            throw new IllegalStateException("Standalone shrubs must not place flowers, grass, or clearings");
        MinecraftRedux.LOGGER.info("Validated independent shrubs and shared lavender in two biomes, including biome boundaries and excluded biomes");
    }

    private static void placeComponents(RegistryAccess registries, Terrain terrain, long seed,
                                        net.minecraft.world.level.chunk.ChunkGenerator generator) {
        var biome = registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(ReduxBiomes.GRAPEVINE_FIELDS).value();
        for (var step : biome.getGenerationSettings().features()) for (var placed : step) {
            var feature = placed.value().feature().value();
            if (feature.config() instanceof LandscapeFeature.Config config && config.component().stage == LandscapeFeature.Stage.VEGETATION)
                feature.place(terrain.level, generator, RandomSource.create(seed++ * 341873128712L), terrain.origin);
            else if (placed.is(MinecraftRedux.id("desert/lush/cacti")))
                placed.value().placeWithBiomeCheck(terrain.level, generator, RandomSource.create(seed++ * 341873128712L), terrain.origin);
        }
    }

	private static void verifyClimate(RegistryAccess registries) {
		var parameters = registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
				.get(ResourceLocation.withDefaultNamespace("overworld")).parameters();
		for (var key : List.of(ReduxBiomes.GRAPEVINE_FIELDS, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU)) {
			if (parameters.values().stream().noneMatch(pair -> pair.getSecond().is(key))) {
				throw new IllegalStateException("Missing Overworld climate entries for " + key.location());
			}
		}
		int fields = 0;
		for (float erosion : new float[]{-0.9F, -0.6F, -0.3F, 0, 0.2F, 0.5F, 0.7F}) {
			for (float weirdness : new float[]{-0.99F, -0.85F, -0.65F, -0.5F, -0.3F, -0.1F, 0, 0.1F, 0.3F, 0.5F, 0.65F, 0.85F, 0.99F}) {
				var biome = parameters.findValue(Climate.target(0.3F, -0.2F, 0.4F, erosion, 0, weirdness));
				if (biome.is(ReduxBiomes.GRAPEVINE_FIELDS)) fields++;
				var hot = parameters.findValue(Climate.target(0.48F, -0.2F, 0.4F, erosion, 0, weirdness));
				if (hot.is(ReduxBiomes.GRAPEVINE_FIELDS)) {
					throw new IllegalStateException("Mediterranean transition consumed hot savanna");
				}
			}
		}
		if (fields == 0 || !parameters.findValue(Climate.target(0.3F, -0.2F, 0.4F, 0.2F, 0, 0)).is(Biomes.RIVER)) {
			throw new IllegalStateException("Mediterranean climate selection or river preservation failed");
		}
		MinecraftRedux.LOGGER.info("Validated Grapevine climate selection: {} fields samples, hotter savannas and rivers preserved", fields);
	}

	private static final class Terrain {
		final Map<BlockPos, BlockState> blocks = new HashMap<>();
		final Map<Long, Integer> heights = new HashMap<>();
		final BlockPos origin;
		final WorldGenLevel level;
		final boolean creek;
        net.minecraft.resources.ResourceKey<Biome> biomeKey = ReduxBiomes.GRAPEVINE_FIELDS;
        int biomeBoundaryX = Integer.MAX_VALUE;

		@SuppressWarnings("unchecked")
		Terrain(RegistryAccess registries, boolean creek, int index) {
			this.creek = creek;
			origin = new BlockPos((index % 12) * 16, 64, (index / 12) * 16);
			var biomeManager = new net.minecraft.world.level.biome.BiomeManager(
					(x, y, z) -> registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(biomeKey), 8675309L);
			level = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[]{WorldGenLevel.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getSeed" -> 8675309L;
                case "getBiomeManager" -> biomeManager;
                case "ensureCanWrite" -> true;
                case "getMinBuildHeight" -> -64;
                case "getMaxBuildHeight" -> 320;
                case "getHeight" -> args == null || args.length == 0 ? 384
                        : heights.getOrDefault(BlockPos.asLong((int)args[1], 0, (int)args[2]), 64);
                case "getHeightmapPos" -> {
                    BlockPos pos = (BlockPos)args[1];
                    yield pos.atY(heights.getOrDefault(BlockPos.asLong(pos.getX(), 0, pos.getZ()), 64));
                }
                case "getBlockState" -> state((BlockPos)args[0]);
                case "getFluidState" -> state((BlockPos)args[0]).getFluidState();
                case "isEmptyBlock" -> state((BlockPos)args[0]).isAir();
                case "isWaterAt" -> state((BlockPos)args[0]).is(Blocks.WATER);
                case "isStateAtPosition" -> ((Predicate<BlockState>)args[1]).test(state((BlockPos)args[0]));
                case "isFluidAtPosition" -> ((Predicate<FluidState>)args[1]).test(state((BlockPos)args[0]).getFluidState());
                case "getBiome" -> registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(
                        ((BlockPos)args[0]).getX() >= biomeBoundaryX ? Biomes.PLAINS : biomeKey);
                case "registryAccess" -> registries;
                case "setBlock" -> {
                    BlockPos pos = ((BlockPos)args[0]).immutable();
                    if (pos.getX() < origin.getX() - 16 || pos.getX() >= origin.getX() + 32
                            || pos.getZ() < origin.getZ() - 16 || pos.getZ() >= origin.getZ() + 32) {
                        throw new IllegalStateException("Feature wrote outside neighboring chunks: " + pos);
                    }
                    BlockState value = (BlockState)args[1];
                    blocks.put(pos, value);
                    if ((value.blocksMotion() && !value.is(BlockTags.LEAVES)) || !value.getFluidState().isEmpty()) {
                        heights.merge(BlockPos.asLong(pos.getX(), 0, pos.getZ()), pos.getY() + 1, Math::max);
                    }
                    yield true;
                }
                case "scheduleTick" -> null;
                default -> throw new UnsupportedOperationException("Terrain test requires implementation of " + method);
            });
		}

		BlockState state(BlockPos pos) {
			return blocks.getOrDefault(pos, pos.getY() > 63 ? Blocks.AIR.defaultBlockState()
					: pos.getY() == 63 ? (creek && pos.getX() == origin.getX() + 7 ? Blocks.WATER : Blocks.GRASS_BLOCK).defaultBlockState()
					: Blocks.DIRT.defaultBlockState());
		}

		long count(Block block) {
			return blocks.values().stream().filter(state -> state.is(block)).count();
		}

		long tallLogs() {
			return blocks.entrySet().stream().filter(entry -> entry.getKey().getY() > 65 && entry.getValue().is(BlockTags.LOGS)).count();
		}

		void verifyDryPatch() {
			long sand = count(Blocks.SAND);
			if (sand == 0) return;
			if (sand < 20 || count(Blocks.STONE) == 0) {
				throw new IllegalStateException("Dry patch lacks coherent sand and rocks at " + origin
						+ " creek=" + creek + " sand=" + sand + " cacti=" + count(Blocks.CACTUS)
						+ " rocks=" + count(Blocks.STONE));
			}
		}

		void verifyPlants() {
			for (var entry : blocks.entrySet()) {
				BlockState state = entry.getValue();
				if (com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(state) != state) {
					throw new IllegalStateException("Grapevine feature generated a removed material at " + entry.getKey());
				}
				if ((state.is(BiomePlants.GOLDEN_GRASS) || state.is(BiomePlants.LAVENDER)) && !state.canSurvive(level, entry.getKey())) {
					throw new IllegalStateException("Ground cover cannot survive at " + entry.getKey());
				} else if (state.is(Blocks.CACTUS)) {
					if (!state.canSurvive(level, entry.getKey())) {
						throw new IllegalStateException("Cactus cannot survive at " + entry.getKey());
					}
					if (state(entry.getKey().below()).is(Blocks.SAND)) {
						int sand = 0;
						for (int dx = -2; dx <= 2; dx++) {
							for (int dz = -2; dz <= 2; dz++) {
								if (state(entry.getKey().offset(dx, -1, dz)).is(Blocks.SAND)) sand++;
							}
						}
						if (sand < 5) throw new IllegalStateException("Cactus lacks a sand patch at " + entry.getKey());
					}
				}
			}
		}
	}
}
