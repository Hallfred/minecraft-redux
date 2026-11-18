package com.haugen.redux;

import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.OreFeatures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ContentRemovalGameTests implements FabricGameTest {
    private static void verifyRecipes(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        for (String name : List.of("acacia_planks", "andesite", "diorite", "granite",
                "glow_item_frame", "white_concrete_powder")) {
            helper.assertTrue(manager.byKey(ResourceLocation.withDefaultNamespace(name)).isEmpty(),
                    "Vanilla recipe must be removed without a generated override: " + name);
        }
        for (String name : List.of("removed_item_output", "removed_block_output", "removed_spawn_egg_output",
                "removed_input", "removed_tag_input")) {
            helper.assertTrue(manager.byKey(testId(name)).isEmpty(), "Unavailable recipe survived: " + name);
        }
        var mixed = manager.byKey(testId("mixed_tag_input"));
        helper.assertTrue(mixed.isPresent(), "A tag with a surviving alternative must retain its recipe");
        helper.assertTrue(mixed.orElseThrow().value().getIngredients().getFirst().test(Items.STICK.getDefaultInstance()),
                "Resolving ingredients too early must not cache empty tag matches");
        helper.assertTrue(manager.byKey(ResourceLocation.withDefaultNamespace("stick")).isPresent(),
                "Ordinary recipes using a mixed vanilla tag must survive");
    }

    private static void verifyLoot(GameTestHelper helper) {
        var registries = helper.getLevel().getServer().reloadableRegistries();
        var params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        var mixed = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, testId("mixed_removal")))
                .getRandomItems(params);
        helper.assertTrue(mixed.size() == 1 && mixed.getFirst().is(Items.DIAMOND),
                "Removed items must be filtered from otherwise usable loot tables");
        for (String name : List.of("entities/phantom", "blocks/granite")) {
            var table = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.withDefaultNamespace(name)));
            helper.assertTrue(table.getRandomItems(params).isEmpty(), "Derived loot table must be empty: " + name);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void worldgenReplacementsPreserveBlockProperties(GameTestHelper helper) {
        var policy = ReduxWorldgenRemovalPolicy.INSTANCE;
        var stairs = Blocks.ACACIA_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.TOP)
                .setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT).setValue(StairBlock.WATERLOGGED, true);
        var replaced = policy.replaceGeneratedBlock(stairs);
        helper.assertTrue(replaced.is(Blocks.OAK_STAIRS)
                        && replaced.getValue(StairBlock.FACING) == Direction.WEST
                        && replaced.getValue(StairBlock.HALF) == Half.TOP
                        && replaced.getValue(StairBlock.SHAPE) == StairsShape.INNER_LEFT
                        && replaced.getValue(StairBlock.WATERLOGGED),
                "Replacing stairs must retain orientation, shape, half and contained water");
        var log = Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        var replacedLog = policy.replaceGeneratedBlock(log);
        helper.assertTrue(replacedLog.is(Blocks.JUNGLE_LOG)
                        && replacedLog.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Z,
                "Replacing stripped logs must retain their axis");
        helper.assertTrue(policy.replaceGeneratedBlock(Blocks.WHITE_CONCRETE_POWDER.defaultBlockState()).is(Blocks.SAND),
                "Concrete powder must become sand even though the target has different properties");
        var untouched = Blocks.OAK_STAIRS.defaultBlockState();
        helper.assertTrue(policy.replaceGeneratedBlock(untouched) == untouched, "Available blocks must be unchanged");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void copperFeaturesLeaveDeepslateIntact(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var origin = helper.absolutePos(BlockPos.ZERO).above(48);
        for (var key : List.of(OreFeatures.ORE_COPPPER_SMALL, OreFeatures.ORE_COPPER_LARGE)) {
            var feature = features.getOrThrow(key);
            for (var material : List.of(Blocks.STONE, Blocks.DEEPSLATE)) {
                var volume = BlockPos.betweenClosed(origin.offset(-7, -5, -7), origin.offset(7, 5, 7));
                for (var pos : volume) level.setBlock(pos, material.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int seed = 0; seed < 4; seed++) feature.place(level, generator, RandomSource.create(seed), origin);
                if (material == Blocks.STONE) {
                    helper.assertTrue(BlockPos.betweenClosedStream(origin.offset(-7, -5, -7), origin.offset(7, 5, 7))
                            .anyMatch(pos -> level.getBlockState(pos).is(Blocks.COPPER_ORE)),
                            "Copper feature should still produce ore in stone: " + key.location());
                } else {
                    for (var pos : volume) helper.assertTrue(level.getBlockState(pos).is(Blocks.DEEPSLATE),
                            "Copper feature replaced deepslate: " + key.location() + " at " + pos);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "content_removal_reload", timeoutTicks = 600)
    public void removalSurvivesDatapackReload(GameTestHelper helper) {
        verifyRecipes(helper);
        verifyLoot(helper);
        var server = helper.getLevel().getServer();
        var reload = server.reloadResources(server.getPackRepository().getSelectedIds());
        helper.succeedWhen(() -> {
            helper.assertTrue(reload.isDone(), "Waiting for datapack reload");
            reload.join();
            verifyRecipes(helper);
            verifyLoot(helper);
        });
    }

    private static ResourceLocation testId(String path) {
        return ResourceLocation.fromNamespaceAndPath("minecraft-redux-gametest", path);
    }
}
