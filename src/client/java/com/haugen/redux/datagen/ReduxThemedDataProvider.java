package com.haugen.redux.datagen;

import com.google.gson.*;
import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

/** Themed data must be a tracked datagen output so cache cleanup cannot delete it. */
final class ReduxThemedDataProvider implements DataProvider {
    private final FabricDataOutput output;
    private final List<CompletableFuture<?>> writes = new ArrayList<>();
    private CachedOutput cache;
    ReduxThemedDataProvider(FabricDataOutput output) { this.output = output; }
    private void save(String path, JsonObject json) {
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
        tag("block", "minecraft", "mineable/shovel", "scree", "peat_mud", "peat_farmland", "hardened_dirt", "dry_clay");
        tag("block", "minecraft", "mineable/pickaxe", "marble", "marble_bricks", "marble_pillar", "spring_limestone", "steam_vent",
                "fulgurite", "marl", "gypsum");
        tag("block", "minecraft", "needs_diamond_tool");
        tag("block", "minecraft", "dirt", "luminous_moss", "peat_mud", "hardened_dirt");
        tag("block", "minecraft", "mushroom_grow_block", "luminous_moss");
        tag("block", "minecraft", "bamboo_plantable_on", "peat_mud");
        tag("block", "minecraft", "replaceable_by_trees");
        tag("block", "minecraft", "flowers", "azalea_flowers");
        tag("item", "minecraft", "flowers", "azalea_flowers");
        tag("block", "minecraft", "flower_pots", "potted_golden_grass", "potted_desert_lily");
        tag("block", "minecraft", "mineable/hoe", "yellow_moss", "orange_moss", "red_moss");
        tag("block", "minecraft", "dirt", "yellow_moss", "orange_moss", "red_moss");
        tag("block", "minecraft", "mineable/pickaxe", "smooth_basalt_iron_ore");
        tag("block", "minecraft", "needs_stone_tool", "smooth_basalt_iron_ore");
        tag("block", "minecraft", "iron_ores", "smooth_basalt_iron_ore");
        tag("item", "minecraft", "iron_ores", "smooth_basalt_iron_ore");
        tag("block", "minecraft", "replaceable_by_trees", "yellow_shrub", "orange_shrub", "stunted_red_shrub");
        JsonObject lang = new JsonObject();
        ThemedBlocks.ALL.keySet().forEach(name -> lang.addProperty("block.minecraft-redux." + name, title(name)));
        ReduxBiomes.definitions().forEach(definition -> lang.addProperty("biome.minecraft-redux." + definition.name(), title(definition.name())));
        lang.addProperty("biome.minecraft-redux.calanchi", "Calanchi Badlands");
        lang.addProperty("block.minecraft-redux.potted_desert_lily", "Potted Desert Lily");
        lang.addProperty("block.minecraft-redux.short_golden_grass", "Short Golden Grass");
        lang.addProperty("block.minecraft-redux.azalea_flowers", "Azalea Flowers");
        for (String biome : List.of("blackwater_river", "dark_swamp", "dark_taiga", "frozen_shore", "mud_beach", "tropical_beach")) {
            lang.addProperty("biome.minecraft-redux." + biome, title(biome));
        }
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
