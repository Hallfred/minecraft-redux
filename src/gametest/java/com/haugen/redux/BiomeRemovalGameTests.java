package com.haugen.redux;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

public class BiomeRemovalGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void savedBiomeSourcesReplaceRetiredBiomesWithoutLosingTheirIds(GameTestHelper helper) {
        var replacements = ReduxWorldgenRemovalPolicy.INSTANCE.biomes();
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (var entry : replacements.entrySet()) {
            var replacement = entry.getValue();
            while (replacements.containsKey(replacement)) replacement = replacements.get(replacement);
            var original = JsonParser.parseString("""
                    {"parameters":{"temperature":-1,"humidity":0,"continentalness":0,
                     "erosion":0,"depth":0,"weirdness":0,"offset":0}}
                    """).getAsJsonObject();
            original.addProperty("biome", entry.getKey().toString());
            var fallback = original.deepCopy();
            fallback.addProperty("biome", replacement.toString());
            fallback.getAsJsonObject("parameters").addProperty("temperature", 1);
            var cells = new JsonArray();
            cells.add(original);
            cells.add(fallback);
            var saved = new JsonObject();
            saved.addProperty("type", "minecraft:multi_noise");
            saved.add("biomes", cells);
            // Decode actual old-save data, then exercise the public biome-selection API.
            var source = (MultiNoiseBiomeSource) BiomeSource.CODEC.parse(ops, saved).getOrThrow();
            helper.assertTrue(source.getNoiseBiome(Climate.target(-1, 0, 0, 0, 0, 0)).is(replacement),
                    "Saved biome source still selects retired biome " + entry.getKey());
        }
        helper.succeed();
    }
}
