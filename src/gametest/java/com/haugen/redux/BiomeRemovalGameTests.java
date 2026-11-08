package com.haugen.redux;

import com.google.gson.JsonParser;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

public class BiomeRemovalGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void allWorldPresetsSampleSurvivingBiomes(GameTestHelper helper) throws Exception {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var removedVanilla = ReduxWorldgenRemovalPolicy.INSTANCE.biomes().keySet();
        var resources = helper.getLevel().getServer().getResourceManager();
        for (String preset : List.of("normal", "large_biomes", "amplified")) {
            var location = ResourceLocation.withDefaultNamespace("worldgen/world_preset/" + preset + ".json");
            try (var reader = resources.getResourceOrThrow(location).openAsReader()) {
                var sourceJson = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("dimensions")
                        .getAsJsonObject("minecraft:overworld").getAsJsonObject("generator")
                        .getAsJsonObject("biome_source");
                var source = (net.minecraft.world.level.biome.MultiNoiseBiomeSource) net.minecraft.world.level.biome.BiomeSource.CODEC
                        .parse(helper.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), sourceJson).getOrThrow();
                var cells = sourceJson.getAsJsonArray("biomes");
                for (var cell : cells) {
                    var id = ResourceLocation.parse(cell.getAsJsonObject().get("biome").getAsString());
                    helper.assertTrue(biomes.containsKey(id), "Raw preset references must remain resolvable for compatibility: " + id);
                    var parameters = cell.getAsJsonObject().getAsJsonObject("parameters");
                    var sampled = source.getNoiseBiome(net.minecraft.world.level.biome.Climate.target(
                            midpoint(parameters, "temperature"), midpoint(parameters, "humidity"),
                            midpoint(parameters, "continentalness"), midpoint(parameters, "erosion"),
                            midpoint(parameters, "depth"), midpoint(parameters, "weirdness")));
                    var sampledId = sampled.unwrapKey().orElseThrow().location();
                    helper.assertTrue(biomes.containsKey(sampledId) && !removedVanilla.contains(sampledId),
                            "Effective climate sampling must use a surviving biome in " + preset + ": " + sampledId);
                }
            }
        }
        helper.succeed();
    }

    private static float midpoint(com.google.gson.JsonObject parameters, String name) {
        var value = parameters.get(name);
        return value.isJsonArray() ? (value.getAsJsonArray().get(0).getAsFloat() + value.getAsJsonArray().get(1).getAsFloat()) / 2
                : value.getAsFloat();
    }
}
