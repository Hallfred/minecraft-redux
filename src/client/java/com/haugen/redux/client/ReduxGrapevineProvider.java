package com.haugen.redux.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;

/** Biomes, features, and the single-block Golden Grass assets. */
final class ReduxGrapevineProvider {
	private static final String PREFIX = "minecraft-redux:";

	static void generate(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves, ZipFile vanilla) throws IOException {
		for (boolean shrublands : new boolean[]{false}) {
			String name = shrublands ? "grapevine_shrublands" : "grapevine_fields";
			JsonObject biome = read(vanilla, "data/minecraft/worldgen/biome/plains.json");
			biome.addProperty("temperature", 1.0);
			biome.addProperty("downfall", shrublands ? 0.2 : 0.3);
			biome.getAsJsonObject("spawners").getAsJsonArray("creature").add(json(
					"{ 'type': 'minecraft:goat', 'weight': 6, 'minCount': 2, 'maxCount': 4 }"));
			JsonObject effects = biome.getAsJsonObject("effects");
			effects.addProperty("grass_color", shrublands ? 0xC8A44E : 0xD8B85C);
			effects.addProperty("foliage_color", 0x7E894B);
			effects.addProperty("water_color", 0x3F9B9B);
			effects.addProperty("water_fog_color", 0x276C72);
			effects.addProperty("sky_color", 0x78A7FF);
			JsonArray vegetation = new JsonArray();
			vegetation.add("minecraft:glow_lichen");
			vegetation.add("minecraft:patch_sugar_cane");
			vegetation.add(PREFIX + name + "_vegetation");
			biome.getAsJsonArray("features").set(9, vegetation);
			// Biomes are authored in main/resources by scripts/generate-themed-biomes.mjs.
			save(output, cache, saves, "data/minecraft-redux/worldgen/configured_feature/" + name + "_vegetation.json",
					json("{ 'type': '" + PREFIX + name + "_vegetation', 'config': {} }"));
			// The feature handles its own complete chunk pass and checks the biome at each position.
			save(output, cache, saves, "data/minecraft-redux/worldgen/placed_feature/" + name + "_vegetation.json",
					json("{ 'feature': '" + PREFIX + name + "_vegetation', 'placement': [] }"));
		}



		save(output, cache, saves, "data/minecraft/tags/block/sword_efficient.json", blockTag());
		save(output, cache, saves, "data/minecraft/tags/block/maintains_farmland.json", blockTag());
		save(output, cache, saves, "data/minecraft-redux/tags/worldgen/biome/spawns_warm_goats.json",
				json("{ 'replace': false, 'values': ['minecraft-redux:grapevine_fields', 'minecraft-redux:marble_cliffs'] }"));
		ReduxGrapevineAssets.generate(output, cache);

		JsonObject loot = read(vanilla, "data/minecraft/loot_table/blocks/short_grass.json");
		loot = JsonParser.parseString(loot.toString().replace("minecraft:short_grass", PREFIX + "golden_grass")
				.replace("minecraft:blocks/short_grass", PREFIX + "blocks/golden_grass")).getAsJsonObject();
		save(output, cache, saves, "data/minecraft-redux/loot_table/blocks/golden_grass.json", loot);
		save(output, cache, saves, "assets/minecraft-redux/blockstates/golden_grass.json",
				json("{ 'variants': { '': { 'model': 'minecraft-redux:block/golden_grass' } } }"));
		save(output, cache, saves, "assets/minecraft-redux/models/block/golden_grass.json",
				json("{ 'parent': 'minecraft:block/cross', 'textures': { 'cross': 'minecraft-redux:block/golden_grass' } }"));
		save(output, cache, saves, "assets/minecraft-redux/models/item/golden_grass.json",
				json("{ 'parent': 'minecraft:item/generated', 'textures': { 'layer0': 'minecraft-redux:block/golden_grass' } }"));

	}

	private static JsonObject blockTag() {
		return json("{ 'replace': false, 'values': ['minecraft-redux:golden_grass', 'minecraft-redux:lavender'] }");
	}

	private static JsonObject json(String text) {
		return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
	}

	private static JsonObject read(ZipFile vanilla, String path) throws IOException {
		try (var reader = new InputStreamReader(vanilla.getInputStream(vanilla.getEntry(path)), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static void save(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves, String path, JsonObject json) {
		saves.add(DataProvider.saveStable(cache, json, output.getOutputFolder().resolve(path)));
	}
}
