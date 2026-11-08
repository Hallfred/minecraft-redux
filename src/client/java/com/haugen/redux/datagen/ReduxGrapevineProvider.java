package com.haugen.redux.datagen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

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
		ReduxGrapevineAssets.generate(output, cache);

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
