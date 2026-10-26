package com.haugen.redux.datagen;

import com.google.gson.*;
import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Themed data must be a tracked datagen output so cache cleanup cannot delete it. */
final class ReduxThemedDataProvider implements DataProvider {
    private final FabricDataOutput output;
    private final List<CompletableFuture<?>> writes = new ArrayList<>();
    private CachedOutput cache;
    ReduxThemedDataProvider(FabricDataOutput output) { this.output = output; }
    private void save(String path, JsonObject json) {
        // Authored resource files already supply these additions and must not be packaged twice.
        if (Files.exists(output.getOutputFolder().resolveSibling("resources").resolve(path))) return;
        writes.add(DataProvider.saveStable(cache, json, output.getOutputFolder().resolve(path)));
    }
    private void tag(String registry, String namespace, String name, String... names) {
        JsonObject json = new JsonObject(); json.addProperty("replace", false);
        JsonArray values = new JsonArray();
        for (String value : names) values.add(value.contains(":") ? value : "minecraft-redux:" + value);
        json.add("values", values);
        save("data/" + namespace + "/tags/" + registry + "/" + name + ".json", json);
    }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        this.cache = cache;
        tag("block", "minecraft", "mineable/shovel", "scree", "peat_mud", "peat_farmland", "ash", "hot_ash", "mossy_peat");
        tag("block", "minecraft", "mineable/pickaxe", "marble", "marble_bricks", "marble_pillar", "marble_grass", "spring_limestone", "steam_vent", "charred_wood", "fulgurite");
        tag("block", "minecraft", "needs_diamond_tool", "charred_wood");
        tag("block", "minecraft", "mineable/axe", "silver_fir_log");
        tag("block", "minecraft", "mineable/hoe", "silver_fir_leaves", "ancient_leaves");
        tag("block", "minecraft", "logs_that_burn", "silver_fir_log");
        tag("item", "minecraft", "logs_that_burn", "silver_fir_log");
        tag("block", "minecraft", "leaves", "silver_fir_leaves", "ancient_leaves");
        tag("item", "minecraft", "leaves", "silver_fir_leaves", "ancient_leaves");
        tag("block", "minecraft", "saplings", "silver_fir_sapling");
        tag("item", "minecraft", "saplings", "silver_fir_sapling");
        tag("block", "minecraft", "dirt", "luminous_moss", "peat_mud", "mossy_peat", "marble_grass");
        tag("block", "minecraft", "bamboo_plantable_on", "peat_mud", "mossy_peat");
        tag("block", "minecraft", "replaceable_by_trees", "mega_fern", "ash", "hot_ash");
        tag("block", "minecraft", "flower_pots", "potted_golden_grass");
        tag("worldgen/biome", "minecraft-redux", "has_alligator", "marsh", "bamboo_wetlands", "tropical_basin");
        tag("worldgen/biome", "minecraft-redux", "has_bass", "marsh", "bamboo_wetlands", "tropical_basin", "cypress_fields");
        tag("worldgen/biome", "minecraft-redux", "has_catfish", "marsh", "bamboo_wetlands", "tropical_basin");
        tag("worldgen/biome", "minecraft-redux", "has_lizard", "golden_wilds", "blooming_dunes", "scorched_dunes", "cypress_fields", "grapevine_fields", "petrified_badlands");
        tag("worldgen/biome", "minecraft-redux", "has_tortoise", "blooming_dunes", "grapevine_fields", "golden_wilds", "cypress_fields");
        tag("worldgen/biome", "minecraft-redux", "has_vulture", "scorched_dunes", "petrified_badlands", "golden_wilds", "marble_cliffs", "charred_forest");
        tag("worldgen/biome", "minecraft-redux", "spawns_warm_goats", "grapevine_fields", "marble_cliffs");
        JsonObject lang = new JsonObject();
        ThemedBlocks.ALL.keySet().forEach(name -> lang.addProperty("block.minecraft-redux." + name, title(name)));
        ReduxBiomes.definitions().forEach(definition -> lang.addProperty("biome.minecraft-redux." + definition.name(), title(definition.name())));
        lang.addProperty("item.minecraft-redux.petrified_shard", "Petrified Shard");
        lang.addProperty("effect.minecraft-redux.restoration", "Restoration");
        lang.addProperty("entity.minecraft-redux.tumbleweed", "Tumbleweed");
        save("assets/minecraft-redux/lang/en_us.json", lang);
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }
    private static String title(String name) {
        return Arrays.stream(name.split("_")).map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1)).collect(java.util.stream.Collectors.joining(" "));
    }
    @Override public String getName() { return "Minecraft Redux themed tags and names"; }
}
