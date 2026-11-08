package com.haugen.redux;

import com.google.gson.JsonParser;
import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import com.haugen.redux.registry.ReduxBlocks;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

public class BiomeRemovalGameTests implements FabricGameTest {
    private static final List<String> REMOVED = List.of("blooming_plateau", "blooming_valley", "highlands",
            "hot_shrubland", "jungle_mountains", "mountain_steppe", "orchid_swamp", "rocky_jungle",
            "savanna_badlands", "savanna_slopes", "steppe", "tropical_jungle");

    @GameTest(template = EMPTY_STRUCTURE)
    public void exclusiveFeaturesAreRemovedAndSharedFeaturesSurvive(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.registryOrThrow(Registries.BIOME);
        for (String name : REMOVED) {
            helper.assertTrue(!biomes.containsKey(MinecraftRedux.id(name)), "Removed biome remains registered: " + name);
        }
        var configured = registries.registryOrThrow(Registries.CONFIGURED_FEATURE);
        var placed = registries.registryOrThrow(Registries.PLACED_FEATURE);
        for (String name : List.of("canyon/blooming/flowers", "forest/flower/cloud_trees", "shrubland/hot/bushes",
                "jungle/rocky/cliff", "swamp/orchid/small/trees_small", "savanna/terracotta")) {
            helper.assertTrue(!configured.containsKey(MinecraftRedux.id(name)), "Exclusive configured feature survived: " + name);
            helper.assertTrue(!placed.containsKey(MinecraftRedux.id(name)), "Exclusive placed feature survived: " + name);
        }
        for (String name : List.of("highlands/trees", "canyon/cliff/grass_upper")) {
            helper.assertTrue(configured.containsKey(MinecraftRedux.id(name)), "Shared feature must survive: " + name);
        }
        var highlands = biomes.getTag(TagKey.create(Registries.BIOME, MinecraftRedux.id("highlands"))).orElseThrow();
        helper.assertTrue(highlands.stream().anyMatch(biome -> biome.is(MinecraftRedux.id("alpine_meadows"))),
                "Removing the Highlands biome must preserve the shared highlands ecological tag");
        helper.succeed();
    }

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

    @GameTest(template = EMPTY_STRUCTURE)
    public void retainedTreesUseTheReplacementPalettes(GameTestHelper helper) {
        assertTreePalette(helper, "coastal/bending_acacia", Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        assertTreePalette(helper, "dark/dark_oak", Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);
        assertTreePalette(helper, "coastal/jungle_tree", ReduxBlocks.PALM_LOG, ReduxBlocks.PALM_LEAVES);
        var policy = ReduxContentRemovalPolicy.INSTANCE;
        for (String family : List.of("acacia", "jungle", "dark_oak")) {
            for (String suffix : List.of("log", "leaves", "sapling", "planks", "stairs", "door", "sign")) {
                var id = ResourceLocation.withDefaultNamespace(family + "_" + suffix);
                var block = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow();
                helper.assertTrue(policy.removesBlock(block) && policy.removesItem(block.asItem().getDefaultInstance()),
                        "Removed wood family must be unavailable: " + id);
            }
            var boat = BuiltInRegistries.ITEM.getOptional(ResourceLocation.withDefaultNamespace(family + "_boat")).orElseThrow();
            helper.assertTrue(policy.removesItem(boat.getDefaultInstance()), "Removed wood boats must be unavailable: " + family);
        }
        helper.assertTrue(ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(Blocks.DARK_OAK_STAIRS.defaultBlockState())
                .is(Blocks.SPRUCE_STAIRS), "Retained structures must replace dark oak building blocks with spruce");
        helper.succeed();
    }

    private static void assertTreePalette(GameTestHelper helper, String name, Block trunk, Block leaves) {
        var feature = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(MinecraftRedux.id(name));
        helper.assertTrue(feature != null && feature.config() instanceof TreeConfiguration, "Retained tree must load: " + name);
        var tree = (TreeConfiguration) feature.config();
        var random = RandomSource.create(1);
        helper.assertTrue(tree.trunkProvider.getState(random, BlockPos.ZERO).is(trunk)
                        && tree.foliageProvider.getState(random, BlockPos.ZERO).is(leaves),
                "Retained tree must use the replacement trunk and foliage: " + name);
    }
}
