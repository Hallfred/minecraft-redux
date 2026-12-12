package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.LandscapeFeature;
import com.haugen.redux.worldgen.placement.DiskLayersPlacement;
import com.haugen.redux.worldgen.placement.LandscapeSurfacePlacement;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import com.google.gson.JsonParser;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Codec and real interpolated column checks; runs as part of runDatagen, without creating a world. */
public final class ReduxWorldgenValidation {
	private ReduxWorldgenValidation() {
	}

	public static void verify(Path generated, Path authored, Path reports) {
		ReduxContentValidation.verifyAssets(generated, authored);
		var info = new PackLocationInfo("redux-validation", Component.literal("Redux validation"), PackSource.BUILT_IN, Optional.empty());
		try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(
				ServerPacksSource.createVanillaPackSource(), new PathPackResources(info, authored), new PathPackResources(info, generated)))) {
			var registries = RegistryDataLoader.load(resources,
					RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY), RegistryDataLoader.WORLDGEN_REGISTRIES);
			// RegistryDataLoader resolves tag holders but does not populate them like a server reload does.
			bindTags(resources, BuiltInRegistries.BLOCK, "tags/block");
			bindTags(resources, registries.registryOrThrow(Registries.PLACED_FEATURE), "tags/worldgen/placed_feature");
			bindTags(resources, registries.registryOrThrow(Registries.BIOME), "tags/worldgen/biome");
			bindTags(resources, registries.registryOrThrow(Registries.STRUCTURE), "tags/worldgen/structure");
			ReduxContentValidation.verify(resources, registries);
			verifyEnchantingMedia(registries);
			var storage = net.minecraft.world.level.storage.LevelStorageSource.createDefault(reports.resolve("template-validation"));
			try (var access = storage.createAccess("structures")) {
				var templates = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager(resources,
						access, net.minecraft.util.datafix.DataFixers.getDataFixer(), BuiltInRegistries.BLOCK.asLookup());
				ContinentalValidation.verify(reports, registries, templates, Boolean.getBoolean("redux.datagen.continentalSurvey"));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			verifyPlacementSpread(registries);
			verifyStructureRarity(registries);
			verifyStrongholds(registries);
			verifyOceanSlopes(resources, registries);
			for (long seed : new long[]{1, 8675309, -2026}) {
				verifyColumns(registries, NoiseGeneratorSettings.OVERWORLD, seed);
			}
		}
	}

	private static void verifyEnchantingMedia(RegistryAccess registries) {
		var book = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK);
		var obsidian = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OBSIDIAN);
		var rabbitFoot = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RABBIT_FOOT);
		var lapis = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LAPIS_LAZULI);
		var quartz = new net.minecraft.world.item.ItemStack(com.haugen.redux.registry.ReduxItems.ENDER_QUARTZ.get());
		var lapisOffer = com.haugen.redux.content.enchantment.EnchantingCatalysts.getOffer(registries, book, obsidian, lapis, 2, 15);
		var quartzOffer = com.haugen.redux.content.enchantment.EnchantingCatalysts.getOffer(registries, book, obsidian, quartz, 2, 15);
		if (lapisOffer.orElseThrow().level != 3 || quartzOffer.orElseThrow().level != 5
				|| com.haugen.redux.content.enchantment.EnchantingCatalysts.getOffer(registries, book, obsidian, quartz, 2, 14).isPresent()
				|| com.haugen.redux.content.enchantment.EnchantingCatalysts.getOffer(registries, book, rabbitFoot, quartz, 2, 15).isPresent()) {
			throw new IllegalStateException("Unexpected lapis or Ender Quartz offer");
		}
	}

	private static <T> void bindTags(ResourceManager resources, net.minecraft.core.Registry<T> registry, String path) {
		var tags = new net.minecraft.tags.TagLoader<net.minecraft.core.Holder<T>>(
				registry::getHolder, path).loadAndBuild(resources);
		registry.bindTags(tags.entrySet().stream().collect(java.util.stream.Collectors.toMap(
				entry -> net.minecraft.tags.TagKey.create(registry.key(), entry.getKey()), entry -> List.copyOf(entry.getValue()))));
	}

	private static void verifyPlacementSpread(RegistryAccess registries) {
		var features = registries.registryOrThrow(Registries.PLACED_FEATURE);
		// Only top-level biome features have a placement context for a vanilla biome check.
		// Walk bound tags as well as direct references, including overrides of vanilla biomes.
		for (var biome : registries.registryOrThrow(Registries.BIOME).entrySet()) {
			for (var step : biome.getValue().getGenerationSettings().features()) for (var holder : step) {
				var id = features.getKey(holder.value());
				if (id != null && id.getNamespace().equals(MinecraftRedux.MOD_ID)
						&& !holder.value().placement().contains(BiomeFilter.biome()))
					throw new IllegalStateException("Missing biome filter on " + id + " in " + biome.getKey().location());
			}
		}
		for (var entry : features.entrySet()) {
			var placement = entry.getValue().placement();
			var config = entry.getValue().feature().value().config();
			if (config instanceof LandscapeFeature.Config landscape) {
				var component = landscape.component();
				// Terrain runs the configured feature directly. Decoration filters each resolved surface position.
				boolean valid = component.stage == LandscapeFeature.Stage.TERRAIN
						? placement.equals(List.of(BiomeFilter.biome()))
						: placement.size() == 2 && placement.getFirst() instanceof LandscapeSurfacePlacement surface
								&& surface.center() == component.singleCenter() && placement.getLast() == BiomeFilter.biome();
				if (!valid) throw new IllegalStateException("Invalid landscape placement for " + entry.getKey().location());
			}
			boolean layerSpread = false;
			int squareSpreads = 0;
			for (var modifier : placement) {
				if (modifier instanceof DiskLayersPlacement && (!(config instanceof DiskConfiguration)
						|| placement.getLast() != BiomeFilter.biome()))
					throw new IllegalStateException("Disk layers require a disk and a final biome filter in " + entry.getKey().location());
				layerSpread |= modifier.type() == net.minecraft.world.level.levelgen.placement.PlacementModifierType.COUNT_ON_EVERY_LAYER;
				if (modifier.type() == net.minecraft.world.level.levelgen.placement.PlacementModifierType.IN_SQUARE) squareSpreads++;
			}
			// CountOnEveryLayer already draws X/Z in 0..15. Spreading again can
			// make the biome zoom request BIOMES status outside the FEATURES dependencies.
			if ((layerSpread && squareSpreads > 0) || squareSpreads > 1)
				throw new IllegalStateException("Repeated horizontal placement spread in " + entry.getKey().location());
		}
	}

	private static void verifyOceanSlopes(ResourceManager resources, RegistryAccess registries) {
		String continents = "minecraft:overworld/continents";
		var id = ResourceLocation.withDefaultNamespace("worldgen/density_function/overworld/offset.json");
		try (var reader = resources.getResourceOrThrow(id).openAsReader()) {
			JsonElement offset = JsonParser.parseReader(reader);
			double previous = sampleOffset(offset, continents, -0.65, registries);
			double deepest = previous;
			for (int step = 1; step <= 470; step++) {
				double current = sampleOffset(offset, continents, -0.65 + step * 0.001, registries);
				// Bound the entire offshore slope, including between spline anchors.
				if (current < previous - 0.00001 || current - previous > 0.003) {
					throw new IllegalStateException("Abrupt or reversed ocean slope at step " + step);
				}
				previous = current;
			}
			if ((previous - deepest) * 128 < 40) throw new IllegalStateException("Overworld ocean depth was lost");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		MinecraftRedux.LOGGER.info("Validated smooth offshore slopes and retained deep basins in the Overworld");
	}

	private static double sampleOffset(JsonElement offset, String continents, double value, RegistryAccess registries) {
		JsonElement probe = offset.deepCopy();
		replaceContinents(probe, continents, value);
		return DensityFunction.DIRECT_CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), probe).getOrThrow()
				.compute(new DensityFunction.SinglePointContext(0, 0, 0));
	}

	private static void replaceContinents(JsonElement element, String continents, double value) {
		if (element.isJsonArray()) {
			element.getAsJsonArray().forEach(child -> replaceContinents(child, continents, value));
		} else if (element.isJsonObject()) {
			var obj = element.getAsJsonObject();
			for (var entry : obj.entrySet()) {
				if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString()
						&& entry.getValue().getAsString().equals(continents)) entry.setValue(new JsonPrimitive(value));
				else replaceContinents(entry.getValue(), continents, value);
			}
		}
	}

	private static void verifyStructureRarity(RegistryAccess registries) {
		try (var vanilla = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(ServerPacksSource.createVanillaPackSource()))) {
			int checked = 0;
			for (var entry : vanilla.listResources("worldgen/structure_set", id -> id.getPath().endsWith(".json")).entrySet()) {
				StructureSet original;
				try (var reader = entry.getValue().openAsReader()) {
					original = StructureSet.DIRECT_CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE),
							JsonParser.parseReader(reader)).getOrThrow();
				}
				String path = entry.getKey().getPath();
				var id = ResourceLocation.withDefaultNamespace(path.substring("worldgen/structure_set/".length(), path.length() - 5));
				var modified = registries.registryOrThrow(Registries.STRUCTURE_SET).get(id);
				if (original.placement() instanceof RandomSpreadStructurePlacement before
						&& modified.placement() instanceof RandomSpreadStructurePlacement after) {
					int baseline = countCandidates(before);
					int reduced = countCandidates(after);
					double ratio = reduced / (double) baseline;
					double retainedShare = 1;
					if (modified.structures().size() < original.structures().size()) {
						var retained = modified.structures().stream().map(StructureSet.StructureSelectionEntry::structure)
								.collect(java.util.stream.Collectors.toSet());
						int originalWeight = original.structures().stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
						int retainedWeight = original.structures().stream().filter(candidate -> retained.contains(candidate.structure()))
								.mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
						retainedShare = retainedWeight / (double) originalWeight;
					}
					if (ratio < 0.18 * retainedShare || ratio > 0.32 * retainedShare)
						throw new IllegalStateException("Unexpected structure density for " + id + ": " + ratio);
				} else if (original.placement() instanceof ConcentricRingsStructurePlacement before
						&& modified.placement() instanceof ConcentricRingsStructurePlacement after) {
					if (after.distance() != before.distance() * 2 || after.count() != before.count()) {
						throw new IllegalStateException("Stronghold ring density or count changed incorrectly");
					}
				} else throw new IllegalStateException("Unsupported structure placement in validation: " + id);
				checked++;
			}
			MinecraftRedux.LOGGER.info("Validated rarity for {} vanilla structure sets", checked);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static int countCandidates(RandomSpreadStructurePlacement placement) {
		int count = 0;
		for (int x = 0; x < 2048; x += placement.spacing()) {
			for (int z = 0; z < 2048; z += placement.spacing()) {
				var candidate = placement.getPotentialStructureChunk(8675309, x, z);
				if (candidate.x < 2048 && candidate.z < 2048
						&& placement.applyAdditionalChunkRestrictions(candidate.x, candidate.z, 8675309)) count++;
			}
		}
		return count;
	}

	private static void verifyStrongholds(RegistryAccess registries) {
		var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
		var biomes = new FixedBiomeSource(registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS));
		var generator = new NoiseBasedChunkGenerator(biomes, settings);
		var stronghold = (StrongholdStructure) registries.registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.withDefaultNamespace("stronghold"));
		for (long seed : new long[]{1, 8675309, -2026}) {
			var state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), seed);
			for (int index = 0; index < 8; index++) {
				// Strongholds use procedural pieces, so no structure template manager is needed.
				var context = new Structure.GenerationContext(registries, generator, biomes, state, null,
						seed, new ChunkPos(index * 127, -index * 71), LevelHeightAccessor.create(-64, 384), biome -> true);
				var pieces = stronghold.findGenerationPoint(context).orElseThrow().getPiecesBuilder();
				var bounds = pieces.getBoundingBox();
				if (bounds.minY() < -54 || (bounds.maxY() > -20 && bounds.minY() != -54)
						|| pieces.build().pieces().stream().noneMatch(piece -> piece instanceof StrongholdPieces.PortalRoom)) {
					throw new IllegalStateException("Stronghold depth or portal room validation failed: " + bounds);
				}
			}
		}
		MinecraftRedux.LOGGER.info("Validated 24 complete stronghold layouts: deep placement, bedrock clearance, and portal rooms");
	}

	private static void verifyColumns(RegistryAccess registries, ResourceKey<NoiseGeneratorSettings> preset, long seed) {
		var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(preset);
		var state = RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), seed);
		var generator = new NoiseBasedChunkGenerator(new FixedBiomeSource(
				registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS)), settings);
		var height = LevelHeightAccessor.create(-64, 384);
		int minFloor = Integer.MAX_VALUE;
		int maxFloor = Integer.MIN_VALUE;
		int reliefSamples = 0;
		for (int x = -65536; x <= 65536 && reliefSamples < 48; x += 512) {
			for (int z = -65536; z <= 65536 && reliefSamples < 48; z += 512) {
				double c = state.router().continents().compute(new DensityFunction.SinglePointContext(x, 0, z));
				// Sample only the deep basin plateau, so continental slope cannot supply the variation.
				if (c < -0.95 || c > -0.65) continue;
				var column = generator.getBaseColumn(x, z, height, state);
				int floor = 62;
				while (floor > -64 && !column.getBlock(floor).isSolid()) floor--;
				minFloor = Math.min(minFloor, floor);
				maxFloor = Math.max(maxFloor, floor);
				reliefSamples++;
			}
		}
		if (reliefSamples < 48 || maxFloor - minFloor < 24 || maxFloor >= 50 || minFloor <= -54) {
			throw new IllegalStateException("Insufficient or excessive deep ocean relief for " + preset.location()
					+ " seed=" + seed + ": samples=" + reliefSamples + ", floor range=" + minFloor + ".." + maxFloor);
		}
		MinecraftRedux.LOGGER.info("Validated deep ocean relief for {} seed={}: floor Y={}..{} across {} basin columns",
				preset.location(), seed, minFloor, maxFloor, reliefSamples);
		NormalNoise river = state.getOrCreateNoise(noise("underground_river"));
		NormalNoise lava = state.getOrCreateNoise(noise("lava_tunnel"));
		int rivers = 0;
		int lavaTunnels = 0;
		int deepOceans = 0;
		int oceanFloorSum = 0;
		for (int x = -8192; x <= 8192 && (rivers < 3 || lavaTunnels < 3 || deepOceans < 8); x += 64) {
			for (int z = -8192; z <= 8192; z += 64) {
				var context = new DensityFunction.SinglePointContext(x, 0, z);
				double continents = state.router().continents().compute(context);
				boolean riverCandidate = rivers < 3 && continents >= -0.11 && state.router().depth().compute(context) >= 0.65
						&& Math.abs(river.getValue(x, 0, z)) < 0.015;
				boolean lavaCandidate = lavaTunnels < 3 && Math.abs(lava.getValue(x, 0, z)) < 0.015;
				boolean oceanCandidate = deepOceans < 8 && continents > -1 && continents < -0.51;
				if (!riverCandidate && !lavaCandidate && !oceanCandidate) continue;
				var column = generator.getBaseColumn(x, z, height, state);
				if (riverCandidate && column.getBlock(58).is(Blocks.WATER) && column.getBlock(67).isAir()) rivers++;
				if (lavaCandidate && column.getBlock(-57).is(Blocks.LAVA) && column.getBlock(-49).isAir()) lavaTunnels++;
				if (oceanCandidate) {
					int floor = 62;
					while (floor > -64 && !column.getBlock(floor).isSolid()) floor--;
					oceanFloorSum += floor;
					deepOceans++;
				}
				if (rivers >= 3 && lavaTunnels >= 3 && deepOceans >= 8) break;
			}
		}
		if (rivers < 3 || lavaTunnels < 3 || deepOceans < 8 || oceanFloorSum / (double) deepOceans > 15) {
			throw new IllegalStateException("Worldgen validation failed for " + preset.location() + " seed=" + seed
					+ ": rivers=" + rivers + ", lava=" + lavaTunnels + ", deep oceans=" + deepOceans
					+ ", mean ocean floor=" + oceanFloorSum / (double) deepOceans);
		}
		MinecraftRedux.LOGGER.info("Validated {} seed={}: {} water-filled rivers, {} lava tunnels, mean deep ocean floor Y={}",
				preset.location(), seed, rivers, lavaTunnels, oceanFloorSum / (double) deepOceans);
	}

	private static ResourceKey<NormalNoise.NoiseParameters> noise(String name) {
		return ResourceKey.create(Registries.NOISE, ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, name));
	}
}
