package com.haugen.redux.datagen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;

/** Biomes, features, and the single-block Golden Grass assets. */
final class ReduxGrapevineProvider {
	static void generate(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves) throws IOException {
		// Chunk passes check surface columns; an origin biome filter samples underground.
		// The biome itself is authored in main/resources; this feature owns its complete chunk pass.
		save(output, cache, saves, "data/minecraft-redux/worldgen/configured_feature/grapevine_fields_vegetation.json",
				json("{ 'type': 'minecraft-redux:grapevine_fields_vegetation', 'config': {} }"));
		save(output, cache, saves, "data/minecraft-redux/worldgen/placed_feature/grapevine_fields_vegetation.json",
				json("{ 'feature': 'minecraft-redux:grapevine_fields_vegetation', 'placement': [] }"));
		save(output, cache, saves, "data/minecraft/tags/block/sword_efficient.json", blockTag());
		save(output, cache, saves, "data/minecraft/tags/block/maintains_farmland.json", blockTag());
		save(output, cache, saves, "data/minecraft-redux/tags/worldgen/biome/spawns_warm_goats.json",
				json("{ 'replace': false, 'values': ['minecraft-redux:grapevine_fields', 'minecraft-redux:marble_cliffs', 'minecraft-redux:wooded_marble_cliffs'] }"));
		ReduxGrapevineAssets.generate(output, cache);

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

	private static void save(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves, String path, JsonObject json) {
		saves.add(DataProvider.saveStable(cache, json, output.getOutputFolder().resolve(path)));
	}
}
