package com.haugen.redux;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.List;

public class StoneRemovalGameTests implements FabricGameTest {
    private static List<Block> removedStones() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            return id.getNamespace().equals("minecraft")
                    && id.getPath().matches("(?:polished_)?(?:diorite|andesite|granite)(?:_(?:stairs|slab|wall))?");
        }).toList();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void allStoneVariantsHaveNoItemsRecipesOrDrops(GameTestHelper helper) {
        var blocks = removedStones();
        var policy = ReduxContentRemovalPolicy.INSTANCE;
        helper.assertTrue(blocks.size() == 21, "The three stone families must include all 21 vanilla variants");
        for (var block : blocks) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            helper.assertTrue(policy.removesBlock(block), "Block is missing from the removal policy: " + id);
            helper.assertTrue(policy.removesItem(new ItemStack(block)), "Block item remains usable: " + id);
            helper.assertTrue(Block.getDrops(block.defaultBlockState(), helper.getLevel(),
                    helper.absolutePos(new BlockPos(2, 1, 2)), null).isEmpty(), "Removed block still drops loot: " + id);
        }
        for (var recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            var result = recipe.value().getResultItem(helper.getLevel().registryAccess());
            helper.assertTrue(blocks.stream().noneMatch(block -> result.is(block.asItem())),
                    "Crafting or stonecutting still produces a removed stone: " + recipe.id());
        }
        helper.assertTrue(!policy.removesBlock(Blocks.STONE) && !policy.removesBlock(Blocks.COBBLESTONE),
                "Replacement stones must remain usable");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void generatedStoneVariantsUseStoneAndKeepTheirShape(GameTestHelper helper) {
        for (var block : removedStones()) {
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            Block expected = path.endsWith("_stairs") ? Blocks.STONE_STAIRS
                    : path.endsWith("_slab") ? Blocks.STONE_SLAB
                    : path.endsWith("_wall") ? Blocks.COBBLESTONE_WALL : Blocks.STONE;
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var replacement = ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(state);
                helper.assertTrue(replacement.is(expected), "Wrong generated replacement for " + state);
                for (var property : state.getProperties()) {
                    if (replacement.hasProperty(property)) {
                        helper.assertTrue(replacement.getValue(property).equals(state.getValue(property)),
                                "Replacement lost " + property.getName() + " for " + state);
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void naturalStoneDepositsLeaveStoneInPlace(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++)
            for (int y = 1; y <= 3; y++)
                for (int z = 1; z <= 3; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
        var features = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (String name : List.of("ore_diorite", "ore_andesite", "ore_granite")) {
            var feature = features.get(ResourceLocation.withDefaultNamespace(name));
            helper.assertTrue(feature != null && feature.feature() == Feature.NO_OP,
                    "Ore features bypass WorldGenRegion and must be disabled in the loaded datapack: " + name);
            feature.place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(),
                    RandomSource.create(42), helper.absolutePos(new BlockPos(2, 2, 2)));
        }
        for (int x = 1; x <= 3; x++)
            for (int y = 1; y <= 3; y++)
                for (int z = 1; z <= 3; z++) {
                    helper.assertTrue(helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.STONE),
                            "Removed deposits must leave ordinary stone in place");
                }
        helper.succeed();
    }
}
