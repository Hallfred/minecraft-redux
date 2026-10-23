package com.haugen.redux.client;

import com.google.common.hash.Hashing;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;

/** Biomes, features, and the untinted golden version of vanilla's two-block grass. */
final class ReduxGrapevineProvider {
	private static final String PREFIX = "minecraft-redux:";

	static void generate(FabricDataOutput output, CachedOutput cache, ArrayList<CompletableFuture<?>> saves, ZipFile vanilla) throws IOException {
		// Keep the placeholder separate so a future olive tree can replace it without changing grove placement.
		JsonObject oliveTree = read(vanilla, "data/minecraft/worldgen/configured_feature/spruce.json");
		JsonObject trunk = oliveTree.getAsJsonObject("config").getAsJsonObject("trunk_placer");
		trunk.addProperty("base_height", 4);
		trunk.addProperty("height_rand_a", 2);
		trunk.addProperty("height_rand_b", 0);
		save(output, cache, saves, "data/minecraft-redux/worldgen/configured_feature/olive_tree_placeholder.json", oliveTree);
		save(output, cache, saves, "data/minecraft-redux/worldgen/configured_feature/olive_grove.json",
				json("{ 'type': 'minecraft-redux:olive_grove', 'config': {} }"));
		save(output, cache, saves, "data/minecraft-redux/worldgen/placed_feature/olive_grove.json", json("""
				{ "feature": "minecraft-redux:olive_grove", "placement": [
				  { "type": "minecraft:rarity_filter", "chance": 20 },
				  { "type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES" }
				] }
				"""));
		for (boolean shrublands : new boolean[]{false, true}) {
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
			vegetation.add(PREFIX + "olive_grove");
			vegetation.add(PREFIX + name + "_vegetation");
			vegetation.add("minecraft:patch_sugar_cane");
			biome.getAsJsonArray("features").set(9, vegetation);
			save(output, cache, saves, "data/minecraft-redux/worldgen/biome/" + name + ".json", biome);
			save(output, cache, saves, "data/minecraft-redux/worldgen/configured_feature/" + name + "_vegetation.json",
					json("{ 'type': '" + PREFIX + name + "_vegetation', 'config': {} }"));
			// The feature handles its own complete chunk pass and checks the biome at each position.
			save(output, cache, saves, "data/minecraft-redux/worldgen/placed_feature/" + name + "_vegetation.json",
					json("{ 'feature': '" + PREFIX + name + "_vegetation', 'placement': [] }"));
		}

		for (String tag : new String[]{"is_overworld", "is_savanna", "has_structure/mineshaft", "has_structure/stronghold",
				"has_structure/ruined_portal_standard", "has_structure/village_savanna", "has_structure/pillager_outpost"}) {
			save(output, cache, saves, "data/minecraft/tags/worldgen/biome/" + tag + ".json",
					json("{ 'replace': false, 'values': ['minecraft-redux:grapevine_fields', 'minecraft-redux:grapevine_shrublands'] }"));
		}
		save(output, cache, saves, "data/minecraft/tags/block/replaceable.json", blockTag());
		save(output, cache, saves, "data/minecraft/tags/block/replaceable_by_trees.json", blockTag());
		save(output, cache, saves, "data/minecraft/tags/block/sword_efficient.json", blockTag());
		save(output, cache, saves, "data/minecraft/tags/block/maintains_farmland.json", blockTag());
		for (String registry : new String[]{"block", "item"}) {
			save(output, cache, saves, "data/minecraft/tags/" + registry + "/flowers.json",
					json("{ 'replace': false, 'values': ['minecraft-redux:lavender_bush'] }"));
		}
		save(output, cache, saves, "data/minecraft-redux/tags/worldgen/biome/spawns_warm_goats.json",
				json("{ 'replace': false, 'values': ['minecraft-redux:grapevine_fields', 'minecraft-redux:grapevine_shrublands'] }"));
		save(output, cache, saves, "assets/minecraft-redux/blockstates/lavender_bush.json",
				json("{ 'variants': { '': { 'model': 'minecraft-redux:block/lavender_bush' } } }"));
		save(output, cache, saves, "assets/minecraft-redux/models/block/lavender_bush.json",
				json("{ 'parent': 'minecraft:block/cross', 'textures': { 'cross': 'minecraft-redux:block/lavender_bush' } }"));
		save(output, cache, saves, "assets/minecraft-redux/models/item/lavender_bush.json",
				json("{ 'parent': 'minecraft:item/generated', 'textures': { 'layer0': 'minecraft-redux:block/lavender_bush' } }"));
		save(output, cache, saves, "data/minecraft-redux/loot_table/blocks/lavender_bush.json", json("""
				{ "type": "minecraft:block", "pools": [ { "rolls": 1,
				  "conditions": [ { "condition": "minecraft:survives_explosion" } ],
				  "entries": [ { "type": "minecraft:item", "name": "minecraft-redux:lavender_bush" } ]
				} ] }
				"""));
		ReduxGrapevineAssets.generate(output, cache);

		JsonObject loot = read(vanilla, "data/minecraft/loot_table/blocks/tall_grass.json");
		// Retain vanilla's paired-half guards so breaking either half only drops once.
		loot = JsonParser.parseString(loot.toString().replace("minecraft:tall_grass", PREFIX + "golden_grass")
				.replace("minecraft:short_grass", PREFIX + "golden_grass")
				.replace("minecraft:blocks/tall_grass", PREFIX + "blocks/golden_grass")).getAsJsonObject();
		for (var pool : loot.getAsJsonArray("pools")) {
			pool.getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("children")
					.get(0).getAsJsonObject().remove("functions");
		}
		save(output, cache, saves, "data/minecraft-redux/loot_table/blocks/golden_grass.json", loot);
		save(output, cache, saves, "assets/minecraft-redux/blockstates/golden_grass.json", json("""
				{ "variants": {
				  "half=lower": { "model": "minecraft-redux:block/golden_grass_bottom" },
				  "half=upper": { "model": "minecraft-redux:block/golden_grass_top" }
				} }
				"""));
		for (String half : new String[]{"bottom", "top"}) {
			save(output, cache, saves, "assets/minecraft-redux/models/block/golden_grass_" + half + ".json",
					json("{ 'parent': 'minecraft:block/cross', 'textures': { 'cross': 'minecraft-redux:block/golden_grass_" + half + "' } }"));
			// Read from Minecraft's client assets; datagen runs in the client source set.
			try (var input = ReduxGrapevineProvider.class.getResourceAsStream("/assets/minecraft/textures/block/tall_grass_" + half + ".png")) {
				if (input == null) throw new IOException("Missing vanilla tall grass texture: " + half);
				var source = ImageIO.read(input);
				// Vanilla uses a gray indexed palette; writing RGB into it discards the gold color.
				var texture = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
				for (int x = 0; x < texture.getWidth(); x++) {
					for (int y = 0; y < texture.getHeight(); y++) {
						int pixel = source.getRGB(x, y);
						int luminance = (((pixel >> 16) & 255) + ((pixel >> 8) & 255) + (pixel & 255)) / 3;
						int red = Math.min(255, (int)(luminance * 1.12) + 38);
						int green = Math.min(255, (int)(luminance * 0.89) + 24);
						int blue = Math.min(255, (int)(luminance * 0.38) + 13);
						texture.setRGB(x, y, (pixel & 0xFF000000) | (red << 16) | (green << 8) | blue);
					}
				}
				var bytes = new ByteArrayOutputStream();
				ImageIO.write(texture, "png", bytes);
				byte[] data = bytes.toByteArray();
				cache.writeIfNeeded(output.getOutputFolder().resolve("assets/minecraft-redux/textures/block/golden_grass_" + half + ".png"),
						data, Hashing.sha1().hashBytes(data));
			}
		}
		save(output, cache, saves, "assets/minecraft-redux/models/item/golden_grass.json", json("""
				{ "parent": "minecraft:item/generated", "textures": { "layer0": "minecraft-redux:block/golden_grass_top" } }
				"""));
		save(output, cache, saves, "assets/minecraft-redux/lang/en_us.json", json("""
				{ "block.minecraft-redux.golden_grass": "Golden Grass",
				  "block.minecraft-redux.lavender_bush": "Lavender Bush",
				  "biome.minecraft-redux.grapevine_fields": "Grapevine Fields",
				  "biome.minecraft-redux.grapevine_shrublands": "Grapevine Shrublands" }
				"""));
	}

	private static JsonObject blockTag() {
		return json("{ 'replace': false, 'values': ['minecraft-redux:golden_grass', 'minecraft-redux:lavender_bush'] }");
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
