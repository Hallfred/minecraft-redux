package com.haugen.redux.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.SharedConstants;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;

/** Generates vanilla-compatible worldgen data from this Minecraft version's original resources. */
public final class ReduxTerrainProvider implements DataProvider {
	private static final String PREFIX = "minecraft-redux:";
	private final FabricDataOutput output;
	private final java.util.Map<String, JsonElement> generatedDensities = new java.util.HashMap<>();
	private final java.util.Map<String, String> continentalCopies = new java.util.HashMap<>();

	public ReduxTerrainProvider(FabricDataOutput output) {
		this.output = output;
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cache) {
		var saves = new ArrayList<CompletableFuture<?>>();
		// Read the Minecraft jar explicitly: classloader lookups would read our own overrides on reruns.
		try (var vanilla = new ZipFile(Path.of(SharedConstants.class.getProtectionDomain()
				.getCodeSource().getLocation().toURI()).toFile())) {
			ReduxContentProvider.generate(output, cache, saves, vanilla);
			var removedStructures = ReduxWorldgenRemovalPolicy.INSTANCE.structures();
			for (var entry : vanilla.stream().filter(entry -> entry.getName().startsWith("data/minecraft/worldgen/structure_set/")
					&& entry.getName().endsWith(".json")).toList()) {
				String path = entry.getName().substring("data/minecraft/worldgen/".length(), entry.getName().length() - 5);
				JsonObject structureSet = read(vanilla, path);
				if (path.equals("structure_set/woodland_mansions")) {
					// Keep Redux's rarity policy while replacing the disabled vanilla mansion.
					structureSet.getAsJsonArray("structures").get(0).getAsJsonObject()
							.addProperty("structure", "minecraft-redux:illager_manor");
				}
				JsonObject placement = structureSet.getAsJsonObject("placement");
				if (path.equals("structure_set/nether_complexes")) {
					var remaining = new com.google.gson.JsonArray();
					int totalWeight = 0;
					int remainingWeight = 0;
					for (var element : structureSet.getAsJsonArray("structures")) {
						var candidate = element.getAsJsonObject();
						int weight = candidate.get("weight").getAsInt();
						totalWeight += weight;
						if (!candidate.get("structure").getAsString().equals("minecraft:bastion_remnant")) {
							remaining.add(candidate);
							remainingWeight += weight;
						}
					}
					structureSet.add("structures", remaining);
					// Removing the bastion's three shares must not turn every candidate into a fortress.
					double frequency = placement.has("frequency") ? placement.get("frequency").getAsDouble() : 1;
					placement.addProperty("frequency", frequency * remainingWeight / totalWeight);
				}
				var retainedStructures = new com.google.gson.JsonArray();
				int totalWeight = 0;
				int retainedWeight = 0;
				for (var candidate : structureSet.getAsJsonArray("structures")) {
					var selection = candidate.getAsJsonObject();
					int weight = selection.get("weight").getAsInt();
					totalWeight += weight;
					ResourceLocation id = ResourceLocation.parse(selection.get("structure").getAsString());
					if (!removedStructures.contains(id)) {
						retainedStructures.add(candidate);
						retainedWeight += weight;
					}
				}
				// Empty biome lists disable sets whose every structure has been removed without making the set empty.
				if (!retainedStructures.isEmpty() && retainedStructures.size() < structureSet.getAsJsonArray("structures").size()) {
					structureSet.add("structures", retainedStructures);
					double frequency = placement.has("frequency") ? placement.get("frequency").getAsDouble() : 1;
					placement.addProperty("frequency", frequency * retainedWeight / totalWeight);
				}
				switch (placement.get("type").getAsString()) {
					case "minecraft:random_spread" -> {
						int spacing = placement.get("spacing").getAsInt();
						if (spacing == 1) {
							// Mineshafts and buried treasure already try every chunk; retain that distribution.
							double frequency = placement.has("frequency") ? placement.get("frequency").getAsDouble() : 1;
							placement.addProperty("frequency", frequency / 4);
						} else {
							// Two times the distance means four times the area per candidate.
							placement.addProperty("spacing", spacing * 2);
							placement.addProperty("separation", placement.get("separation").getAsInt() * 2);
						}
					}
					case "minecraft:concentric_rings" -> // Keep all strongholds and End access, spreading the rings over four times the area.
                            placement.addProperty("distance", placement.get("distance").getAsInt() * 2);
					default -> throw new IllegalStateException("Unsupported structure placement: " + placement);
				}
				save(saves, cache, "minecraft", path, structureSet);
			}

			for (String noise : new String[]{"temperature", "vegetation", "continentalness", "erosion",
					"ridge", "temperature_large", "vegetation_large", "continentalness_large", "erosion_large"}) {
				JsonObject parameters = read(vanilla, "noise/" + noise);
				parameters.addProperty("firstOctave", parameters.get("firstOctave").getAsInt() - 1);
				save(saves, cache, "minecraft", "noise/" + noise, parameters);
			}

			save(saves, cache, "minecraft-redux", "noise/underground_river", noise(-8, 1, 0.5, 0.25));
			save(saves, cache, "minecraft-redux", "noise/lava_tunnel", noise(-6, 1, 0.5, 0.25));
			save(saves, cache, "minecraft-redux", "noise/ocean_basins", noise(-9, 1, 0.5, 0.25));
			save(saves, cache, "minecraft-redux", "noise/ocean_ridges", noise(-7, 1, 0.5, 0.25));
			// Broad basins plus narrower winding ridges; offset units correspond to about 128 blocks.
			JsonObject relief = binary("add", binary("mul", 0.20, noiseFunction(PREFIX + "ocean_basins")),
					binary("mul", 0.16, binary("add", 0.25, binary("mul", -1,
							unary("abs", noiseFunction(PREFIX + "ocean_ridges"))))));
			JsonObject boundedRelief = type("clamp");
			boundedRelief.add("input", relief);
			boundedRelief.addProperty("min", -0.20);
			boundedRelief.addProperty("max", 0.20);
			save(saves, cache, "minecraft-redux", "density_function/ocean/relief", unary("cache_2d", boundedRelief));
			JsonObject riverNoise = unary("cache_2d", noiseFunction(PREFIX + "underground_river"));
			JsonObject lavaNoise = unary("cache_2d", noiseFunction(PREFIX + "lava_tunnel"));
			save(saves, cache, "minecraft-redux", "density_function/river/path", riverNoise);
			save(saves, cache, "minecraft-redux", "density_function/lava/path", lavaNoise);

			// Tapered cross sections: river floor Y=50, roof Y=78; lava floor Y=-60, roof Y=-44.
			JsonObject riverTube = tube(PREFIX + "river/path", 50, 78);
			JsonObject lavaTube = unary("interpolated", tube(PREFIX + "lava/path", -60, -44));
			save(saves, cache, "minecraft-redux", "density_function/lava/tunnel", lavaTube);

			String continents = "minecraft:overworld/continents";
			String offset = "minecraft:overworld/offset";
			JsonObject oceanOffset = read(vanilla, "density_function/overworld/offset");
			if (deepenOceans(oceanOffset, continents) != 1) {
				throw new IllegalStateException("Expected one continental offset spline for the Overworld");
			}
			save(saves, cache, "minecraft", "density_function/overworld/offset", oceanOffset);

			// Only inland terrain with enough cover. Vanilla surface height is approximately 128*(1+offset).
			JsonObject inland = choice(continents, -0.11, 2, 1, 0);
			JsonObject covered = choice(offset, -0.35, 2, inland, 0);
			JsonObject river = unary("interpolated", choice(covered, 0.5, 1.5, riverTube, 1));
			String riverId = PREFIX + "river/overworld";
			save(saves, cache, "minecraft-redux", "density_function/river/overworld", river);

			// Aquifer centers are up to a cell away from a tunnel. Widen the wet mask to include them.
			JsonObject wet = choice(unary("abs", PREFIX + "river/path"), 0, 0.2,
					choice("minecraft:y", 24, 104, covered, 0), 0);
			String wetId = PREFIX + "river/wet_overworld";
			save(saves, cache, "minecraft-redux", "density_function/river/wet_overworld", wet);

			JsonObject settings = read(vanilla, "noise_settings/overworld");
			var surfaceRules = new com.google.gson.JsonArray();
			surfaceRules.add(net.minecraft.world.level.levelgen.SurfaceRules.RuleSource.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,
					com.haugen.redux.worldgen.ReduxSurfaceRules.makeRules()).getOrThrow());
			JsonElement inheritedSurfaces = settings.get("surface_rule").deepCopy();
			inheritBiomeSurfaces(inheritedSurfaces);
			surfaceRules.add(inheritedSurfaces);
			var surfaces = new JsonObject(); surfaces.addProperty("type", "minecraft:sequence"); surfaces.add("sequence", surfaceRules);
			settings.add("surface_rule", surfaces);
			JsonObject router = settings.getAsJsonObject("noise_router");
			router.add("final_density", binary("min", router.get("final_density"),
					binary("min", riverId, PREFIX + "lava/tunnel")));
			// Full floodedness selects the global water level (Y=63), leaving air above it.
			router.add("fluid_level_floodedness", choice(wetId, 0.5, 1.5, 1, router.get("fluid_level_floodedness")));
			router.add("barrier", choice(wetId, 0.5, 1.5, -1, router.get("barrier")));
			save(saves, cache, "minecraft", "noise_settings/overworld", settings);
			ContinentalTerrainData.generate(output, cache, saves, settings, generatedDensities, continentalCopies);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		} catch (URISyntaxException e) {
			throw new IllegalStateException("Cannot locate vanilla Minecraft resources", e);
		}
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
	}

	private void save(ArrayList<CompletableFuture<?>> saves, CachedOutput cache, String namespace, String path, JsonObject data) {
		if (path.startsWith("density_function/")) generatedDensities.put(namespace + ":" + path.substring("density_function/".length()), data);
		saves.add(DataProvider.saveStable(cache, data,
				output.getOutputFolder().resolve("data/" + namespace + "/worldgen/" + path + ".json")));
	}

	/** Biome tags do not make vanilla's exact-ID surface predicates recognize Redux variants. */
	private static void inheritBiomeSurfaces(JsonElement element) {
		if (element.isJsonArray()) {
			for (var child : element.getAsJsonArray()) inheritBiomeSurfaces(child);
		} else if (element.isJsonObject()) {
			var object = element.getAsJsonObject();
			if (object.has("type") && object.get("type").getAsString().equals("minecraft:biome")) {
				var ids = object.getAsJsonArray("biome_is");
				var parents = ids.asList().stream().map(JsonElement::getAsString).collect(java.util.stream.Collectors.toSet());
				com.haugen.redux.content.biome.BiomeCatalog.entries().forEach((id, definition) -> {
					if (parents.contains(definition.vanillaSource().toString())) ids.add(id.toString());
				});
			}
			for (var entry : object.entrySet()) inheritBiomeSurfaces(entry.getValue());
		}
	}

	private static JsonObject read(ZipFile vanilla, String path) throws IOException {
		var entry = vanilla.getEntry("data/minecraft/worldgen/" + path + ".json");
		if (entry == null) throw new IOException("Missing vanilla worldgen resource: " + path);
		try (var reader = new InputStreamReader(vanilla.getInputStream(entry), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static int deepenOceans(JsonElement element, String continents) {
		int changed = 0;
		if (element.isJsonArray()) {
			for (JsonElement child : element.getAsJsonArray()) changed += deepenOceans(child, continents);
		} else if (element.isJsonObject()) {
			JsonObject obj = element.getAsJsonObject();
			if (obj.has("type") && obj.get("type").getAsString().equals("minecraft:spline")
					&& obj.getAsJsonObject("spline").get("coordinate").getAsString().equals(continents)) {
				JsonObject spline = obj.getAsJsonObject("spline");
				var points = new com.google.gson.JsonArray();
				// A shallow shelf and a long continental slope replace the two abrupt depth steps.
				// Nonzero tangents keep the descent moving smoothly between shelf and basin.
				for (double[] point : new double[][]{
						{-1.1, 0.044, 0}, {-1.02, -0.60, 0}, {-0.65, -0.60, 0},
						{-0.45, -0.42, 1.1}, {-0.30, -0.24, 1.1},
						{-0.22, -0.12, 0}, {-0.18, -0.12, 0}}) {
					points.add(splinePoint(point[0], point[1], point[2]));
				}
				for (JsonElement point : spline.getAsJsonArray("points")) {
					if (point.getAsJsonObject().get("location").getAsDouble() > -0.18) points.add(point.deepCopy());
				}
				spline.add("points", points);
				JsonObject base = obj.deepCopy();
				// Relief fades out before the shelf and mushroom islands. Apply it inside vanilla blending.
				JsonObject mask = type("spline");
				JsonObject maskSpline = new JsonObject();
				maskSpline.addProperty("coordinate", continents);
				var maskPoints = new com.google.gson.JsonArray();
				for (double[] point : new double[][]{{-1.05, 0}, {-0.95, 1}, {-0.55, 1}, {-0.25, 0}}) {
					maskPoints.add(splinePoint(point[0], point[1], 0));
				}
				maskSpline.add("points", maskPoints);
				mask.add("spline", maskSpline);
				obj.remove("spline");
				obj.addProperty("type", "minecraft:add");
				obj.add("argument1", base);
				obj.add("argument2", binary("mul", mask, PREFIX + "ocean/relief"));
				return 1;
			}
			for (var entry : obj.entrySet()) changed += deepenOceans(entry.getValue(), continents);
		}
		return changed;
	}

	private static JsonObject splinePoint(double location, double value, double derivative) {
		JsonObject point = new JsonObject();
		point.addProperty("location", location);
		point.addProperty("value", value);
		point.addProperty("derivative", derivative);
		return point;
	}

	private static JsonObject tube(String path, int floor, int roof) {
		return binary("add", -1, binary("add", binary("mul", 12, unary("abs", path)),
				unary("abs", gradient(floor, roof, -1, 1))));
	}

	private static JsonObject noise(int octave, double... amplitudes) {
		JsonObject result = new JsonObject();
		result.addProperty("firstOctave", octave);
		var array = new com.google.gson.JsonArray();
		for (double amplitude : amplitudes) array.add(amplitude);
		result.add("amplitudes", array);
		return result;
	}

	private static JsonObject noiseFunction(String noise) {
		JsonObject result = type("noise");
		result.addProperty("noise", noise);
		result.addProperty("xz_scale", 1);
		result.addProperty("y_scale", 0);
		return result;
	}

	private static JsonObject gradient(int from, int to, double low, double high) {
		JsonObject result = type("y_clamped_gradient");
		result.addProperty("from_y", from);
		result.addProperty("to_y", to);
		result.addProperty("from_value", low);
		result.addProperty("to_value", high);
		return result;
	}

	private static JsonObject choice(Object input, double min, double max, Object inside, Object outside) {
		JsonObject result = type("range_choice");
		result.add("input", json(input));
		result.addProperty("min_inclusive", min);
		result.addProperty("max_exclusive", max);
		result.add("when_in_range", json(inside));
		result.add("when_out_of_range", json(outside));
		return result;
	}

	private static JsonObject unary(String type, Object argument) {
		JsonObject result = type(type);
		result.add("argument", json(argument));
		return result;
	}

	private static JsonObject binary(String type, Object a, Object b) {
		JsonObject result = type(type);
		result.add("argument1", json(a));
		result.add("argument2", json(b));
		return result;
	}

	private static JsonObject type(String type) {
		JsonObject result = new JsonObject();
		result.addProperty("type", "minecraft:" + type);
		return result;
	}

	private static JsonElement json(Object value) {
		if (value instanceof JsonElement element) return element;
		if (value instanceof Number number) return new com.google.gson.JsonPrimitive(number);
		return new com.google.gson.JsonPrimitive((String) value);
	}

	@Override
	public String getName() {
		return "Minecraft Redux world generation";
	}
}
