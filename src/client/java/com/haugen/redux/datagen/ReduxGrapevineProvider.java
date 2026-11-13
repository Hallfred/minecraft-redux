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
