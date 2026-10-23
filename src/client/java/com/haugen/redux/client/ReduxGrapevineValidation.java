package com.haugen.redux.client;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.worldgen.GrapevineVegetationFeature;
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
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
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
		var tags = new TagLoader<Holder<Block>>(id -> BuiltInRegistries.BLOCK.getHolder(id).map(holder -> holder), "tags/block")
				.loadAndBuild(resources);
		BuiltInRegistries.BLOCK.bindTags(tags.entrySet().stream().collect(Collectors.toMap(
				entry -> TagKey.create(Registries.BLOCK, entry.getKey()), entry -> List.copyOf(entry.getValue()))));
		verifyOliveGroves(registries);

		for (boolean shrublands : new boolean[]{false, true}) {
			long grass = 0, bushes = 0, lavender = 0, cacti = 0, rocks = 0, terracotta = 0, sandstone = 0, dryTrees = 0, wetTrees = 0;
			long snapdragons = 0, olives = 0, cypresses = 0;
			for (int index = 0; index < 96; index++) {
				var dry = new Terrain(registries, shrublands, false, index);
				var wet = new Terrain(registries, shrublands, true, index);
				var feature = new GrapevineVegetationFeature(shrublands);
				feature.place(NoneFeatureConfiguration.INSTANCE, dry.level, null, RandomSource.create(index), dry.origin);
				feature.place(NoneFeatureConfiguration.INSTANCE, wet.level, null, RandomSource.create(index), wet.origin);
				grass += dry.count(ReduxBlocks.GOLDEN_GRASS);
				bushes += dry.count(Blocks.OAK_LEAVES);
				lavender += dry.count(ReduxBlocks.LAVENDER.get());
				snapdragons += dry.count(ReduxBlocks.SNAPDRAGON.get());
				olives += dry.count(ReduxBlocks.OLIVE.log) + wet.count(ReduxBlocks.OLIVE.log);
				cypresses += dry.count(ReduxBlocks.CYPRESS.log) + wet.count(ReduxBlocks.CYPRESS.log);
				cacti += dry.count(Blocks.CACTUS);
				rocks += dry.count(Blocks.STONE) + dry.count(Blocks.ANDESITE);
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
					|| snapdragons == 0 || olives == 0 || cypresses == 0
					|| wetTrees < dryTrees + 100
					|| (!shrublands && dryTrees != 0) || (shrublands && (dryTrees == 0 || rocks == 0))) {
				throw new IllegalStateException("Grapevine vegetation coverage failed: shrublands=" + shrublands
						+ " grass=" + grass + " bushes=" + bushes + " cacti=" + cacti + " rocks=" + rocks
						+ " dry/wet logs=" + dryTrees + "/" + wetTrees);
			}
			MinecraftRedux.LOGGER.info("Validated 192 {} feature placements: {} grass halves, {} bush leaves, {} lavender, {} cactus blocks, {} rocks, dry/wet tree logs={}/{}",
					shrublands ? "shrublands" : "fields", grass, bushes, lavender, cacti, rocks, dryTrees, wetTrees);
			MinecraftRedux.LOGGER.info("Validated warm terrain accents: {} terracotta and {} sandstone blocks", terracotta, sandstone);
			MinecraftRedux.LOGGER.info("Validated Grapevine snapdragons: {} halves; olive/cypress logs={}/{}", snapdragons, olives, cypresses);
		}
		var dry = new Terrain(registries, false, false, 0);
		dry.blocks.put(new BlockPos(8, 50, 8), Blocks.WATER.defaultBlockState());
		if (GrapevineVegetationFeature.hasSurfaceWater(dry.level, new BlockPos(8, 64, 8))) {
			throw new IllegalStateException("Underground water incorrectly attracts surface woodland");
		}
	}

	private static void verifyOliveGroves(RegistryAccess registries) {
		var grove = registries.registryOrThrow(Registries.CONFIGURED_FEATURE).get(MinecraftRedux.id("olive_grove"));
		int trees = 0;
		for (boolean shrublands : new boolean[]{false, true}) {
			for (int index = 0; index < 32; index++) {
				var terrain = new Terrain(registries, shrublands, false, index);
				if (!grove.place(terrain.level, null, RandomSource.create(index), terrain.origin)) {
					throw new IllegalStateException("Olive grove failed on open soil");
				}
				long trunks = terrain.blocks.entrySet().stream()
						.filter(entry -> entry.getKey().getY() == 64 && entry.getValue().is(ReduxBlocks.OLIVE.log)).count();
				if (trunks < 8 || terrain.count(ReduxBlocks.OLIVE.leaves) == 0) {
					throw new IllegalStateException("Olive grove must contain multiple leafy olive trees: " + trunks);
				}
				trees += (int)trunks;
			}
		}
		var unsupported = new Terrain(registries, false, false, 0);
		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) unsupported.blocks.put(new BlockPos(x, 63, z), Blocks.SAND.defaultBlockState());
		}
		if (grove.place(unsupported.level, null, RandomSource.create(0), unsupported.origin)) {
			throw new IllegalStateException("Olive grove grew on sand");
		}
		var otherBiome = new Terrain(registries, false, false, 0);
		otherBiome.grapevineBiome = false;
		if (grove.place(otherBiome.level, null, RandomSource.create(0), otherBiome.origin)) {
			throw new IllegalStateException("Olive grove grew outside Grapevine biomes");
		}
		MinecraftRedux.LOGGER.info("Validated 64 olive groves with {} olive trunk base blocks; sand and other biomes excluded", trees);
	}

	private static void verifyClimate(RegistryAccess registries) {
		var parameters = registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
				.get(ResourceLocation.withDefaultNamespace("overworld")).parameters();
		for (var key : List.of(ReduxBiomes.GRAPEVINE_FIELDS, ReduxBiomes.GRAPEVINE_SHRUBLANDS, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU)) {
			if (parameters.values().stream().noneMatch(pair -> pair.getSecond().is(key))) {
				throw new IllegalStateException("Missing Overworld climate entries for " + key.location());
			}
		}
		int fields = 0, shrublands = 0;
		for (float erosion : new float[]{-0.9F, -0.6F, -0.3F, 0, 0.2F, 0.5F, 0.7F}) {
			for (float weirdness : new float[]{-0.99F, -0.85F, -0.65F, -0.5F, -0.3F, -0.1F, 0, 0.1F, 0.3F, 0.5F, 0.65F, 0.85F, 0.99F}) {
				var biome = parameters.findValue(Climate.target(0.3F, -0.2F, 0.4F, erosion, 0, weirdness));
				if (biome.is(ReduxBiomes.GRAPEVINE_FIELDS)) fields++;
				if (biome.is(ReduxBiomes.GRAPEVINE_SHRUBLANDS)) shrublands++;
				var hot = parameters.findValue(Climate.target(0.48F, -0.2F, 0.4F, erosion, 0, weirdness));
				if (hot.is(ReduxBiomes.GRAPEVINE_FIELDS) || hot.is(ReduxBiomes.GRAPEVINE_SHRUBLANDS)) {
					throw new IllegalStateException("Mediterranean transition consumed hot savanna");
				}
			}
		}
		if (fields == 0 || shrublands == 0 || !parameters.findValue(Climate.target(0.3F, -0.2F, 0.4F, 0.2F, 0, 0)).is(Biomes.RIVER)) {
			throw new IllegalStateException("Mediterranean climate selection or river preservation failed");
		}
		MinecraftRedux.LOGGER.info("Validated Grapevine climate selection: {} fields and {} shrublands samples, hotter savannas and rivers preserved", fields, shrublands);
	}

	private static final class Terrain {
		final Map<BlockPos, BlockState> blocks = new HashMap<>();
		final Map<Long, Integer> heights = new HashMap<>();
		final BlockPos origin;
		final WorldGenLevel level;
		final boolean creek;
		boolean grapevineBiome = true;

		@SuppressWarnings("unchecked")
		Terrain(RegistryAccess registries, boolean shrublands, boolean creek, int index) {
			this.creek = creek;
			origin = new BlockPos((index % 12) * 16, 64, (index / 12) * 16);
			Holder<Biome> biome = registries.registryOrThrow(Registries.BIOME)
					.getHolderOrThrow(shrublands ? ReduxBiomes.GRAPEVINE_SHRUBLANDS : ReduxBiomes.GRAPEVINE_FIELDS);
			level = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[]{WorldGenLevel.class}, (proxy, method, args) -> {
				return switch (method.getName()) {
					case "getSeed" -> 8675309L;
					case "ensureCanWrite" -> true;
					case "getMinBuildHeight" -> -64;
					case "getMaxBuildHeight" -> 320;
					case "getHeight" -> heights.getOrDefault(BlockPos.asLong((int)args[1], 0, (int)args[2]), 64);
					case "getBlockState" -> state((BlockPos)args[0]);
					case "getFluidState" -> state((BlockPos)args[0]).getFluidState();
					case "isEmptyBlock" -> state((BlockPos)args[0]).isAir();
					case "isWaterAt" -> state((BlockPos)args[0]).is(Blocks.WATER);
					case "isStateAtPosition" -> ((Predicate<BlockState>)args[1]).test(state((BlockPos)args[0]));
					case "isFluidAtPosition" -> ((Predicate<FluidState>)args[1]).test(state((BlockPos)args[0]).getFluidState());
					case "getBiome" -> grapevineBiome ? biome : registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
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
				};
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
			if (sand < 20 || count(Blocks.CACTUS) == 0 || count(Blocks.STONE) + count(Blocks.ANDESITE) == 0) {
				throw new IllegalStateException("Dry patch lacks combined sand, rocks, or cacti at " + origin
						+ " creek=" + creek + " sand=" + sand + " cacti=" + count(Blocks.CACTUS)
						+ " rocks=" + (count(Blocks.STONE) + count(Blocks.ANDESITE)));
			}
		}

		void verifyPlants() {
			for (var entry : blocks.entrySet()) {
				BlockState state = entry.getValue();
				if (state.is(ReduxBlocks.GOLDEN_GRASS) || state.is(ReduxBlocks.SNAPDRAGON.get())) {
					boolean lower = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER;
					BlockState other = state(lower ? entry.getKey().above() : entry.getKey().below());
					if (!state.canSurvive(level, entry.getKey()) || !other.is(state.getBlock())
							|| other.getValue(DoublePlantBlock.HALF) == state.getValue(DoublePlantBlock.HALF)) {
						throw new IllegalStateException("Broken double plant pair at " + entry.getKey());
					}
				} else if (state.is(ReduxBlocks.LAVENDER.get()) && !state.canSurvive(level, entry.getKey())) {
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
