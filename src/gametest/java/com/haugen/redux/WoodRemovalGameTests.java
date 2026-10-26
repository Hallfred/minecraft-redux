package com.haugen.redux;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class WoodRemovalGameTests implements FabricGameTest {
    private static void assertOrdinaryPlankCrafting(GameTestHelper helper) {
        for (String family : List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "crimson", "warped", "bamboo", "palm", "cypress")) {
            String namespace = (family.equals("palm") || family.equals("cypress")) ? MinecraftRedux.MOD_ID : "minecraft";
            String source = family.equals("bamboo") ? "bamboo_block"
                    : family.equals("crimson") || family.equals("warped") ? family + "_stem" : family + "_log";
            var log = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, source));
            String plankFamily = family.equals("jungle") || family.equals("acacia") || family.equals("cypress") ? "oak" : family;
            var planks = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(plankFamily.equals("oak") ? "minecraft" : namespace, plankFamily + "_planks"));
            var input = CraftingInput.of(1, 1, List.of(new ItemStack(log)));
            var holder = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
            helper.assertTrue(holder.isPresent(), "Ordinary log must still craft planks: " + family);
            var result = holder.orElseThrow().value().assemble(input, helper.getLevel().registryAccess());
            helper.assertTrue(result.is(planks) && result.getCount() == (family.equals("bamboo") ? 2 : 4),
                    "Log must craft the intended plank type and count: " + family);
        }
    }

    private static List<Block> removedWood() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            return id.getNamespace().equals("minecraft") && (id.getPath().startsWith("stripped_")
                    || id.getPath().endsWith("_wood") || id.getPath().endsWith("_hyphae"));
        }).toList();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void jungleAndAcaciaTreesRemainUsableWithoutTheirPlanks(GameTestHelper helper) {
        var policy = ReduxContentRemovalPolicy.INSTANCE;
        for (var block : List.of(Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Blocks.JUNGLE_SAPLING,
                Blocks.POTTED_JUNGLE_SAPLING, Blocks.ACACIA_LOG, Blocks.ACACIA_LEAVES,
                Blocks.ACACIA_SAPLING, Blocks.POTTED_ACACIA_SAPLING)) {
            helper.assertTrue(!policy.removesBlock(block) && !policy.removesItem(new ItemStack(block)),
                    "Tree blocks and items must remain usable: " + block);
            helper.assertTrue(ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(block.defaultBlockState()).is(block),
                    "Worldgen must preserve restored tree blocks: " + block);
        }
        for (var block : List.of(Blocks.JUNGLE_LOG, Blocks.ACACIA_LOG, Blocks.JUNGLE_SAPLING, Blocks.ACACIA_SAPLING)) {
            helper.assertTrue(Block.getDrops(block.defaultBlockState(), helper.getLevel(),
                    helper.absolutePos(new BlockPos(2, 1, 2)), null).stream().anyMatch(stack -> stack.is(block.asItem())),
                    "Restored logs and saplings must retain their drops: " + block);
        }
        for (var planks : List.of(Blocks.JUNGLE_PLANKS, Blocks.ACACIA_PLANKS)) {
            helper.assertTrue(policy.removesBlock(planks) && policy.removesItem(new ItemStack(planks)),
                    "Species-specific planks must remain removed: " + planks);
            helper.assertTrue(helper.getLevel().getRecipeManager().getRecipes().stream().noneMatch(holder ->
                            holder.value().getResultItem(helper.getLevel().registryAccess()).is(planks.asItem())),
                    "No recipe may produce removed planks: " + planks);
        }
        assertOrdinaryPlankCrafting(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void ordinaryLogsStillCraftPlanks(GameTestHelper helper) {
        assertOrdinaryPlankCrafting(helper);
        var planks = new ItemStack(Items.OAK_PLANKS);
        var input = CraftingInput.of(1, 2, List.of(planks.copy(), planks.copy()));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent() && recipe.orElseThrow().value()
                        .assemble(input, helper.getLevel().registryAccess()).is(Items.STICK),
                "Other tag-based recipes must also survive removal filtering");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "recipe_reload", timeoutTicks = 400)
    public void plankCraftingSurvivesDatapackReload(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var reload = server.reloadResources(server.getPackRepository().getSelectedIds());
        helper.succeedWhen(() -> {
            helper.assertTrue(reload.isDone(), "Waiting for datapack reload");
            reload.join();
            assertOrdinaryPlankCrafting(helper);
            for (var holder : helper.getLevel().getRecipeManager().getRecipes()) {
                helper.assertTrue(ReduxContentRemovalPolicy.INSTANCE.removesRecipe(holder.id(), holder.value(),
                                helper.getLevel().registryAccess()),
                        "Datapack reload restored a removed recipe: " + holder.id());
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void allWoodVariantsAreRemovedFromRecipesAndDrops(GameTestHelper helper) {
        var removed = removedWood();
        var policy = ReduxContentRemovalPolicy.INSTANCE;
        helper.assertTrue(removed.size() == 31, "All 31 vanilla stripped/all-bark variants must be covered");
        for (var block : removed) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            helper.assertTrue(policy.removesBlock(block) && policy.removesItem(new ItemStack(block)),
                    "Wood variant remains usable: " + id);
            helper.assertTrue(Block.getDrops(block.defaultBlockState(), helper.getLevel(),
                    helper.absolutePos(new BlockPos(2, 1, 2)), null).isEmpty(), "Removed wood still drops items: " + id);
        }
        for (var holder : helper.getLevel().getRecipeManager().getRecipes()) {
            var result = holder.value().getResultItem(helper.getLevel().registryAccess());
            helper.assertTrue(removed.stream().noneMatch(block -> result.is(block.asItem())),
                    "A recipe still produces removed wood: " + holder.id());
        }
        for (var block : List.of(Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.DARK_OAK_LOG,
                Blocks.MANGROVE_LOG, Blocks.CHERRY_LOG, Blocks.CRIMSON_STEM, Blocks.WARPED_STEM, Blocks.BAMBOO_BLOCK)) {
            helper.assertTrue(!policy.removesBlock(block), "Ordinary logs/stems must remain available");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void worldgenWoodReplacementsAreUsableAndPreserveAxis(GameTestHelper helper) {
        var policy = ReduxWorldgenRemovalPolicy.INSTANCE;
        for (var block : removedWood()) {
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath().replaceFirst("^stripped_", "");
            path = path.replace("_wood", "_log").replace("_hyphae", "_stem");
            if (path.equals("acacia_log") || path.equals("jungle_log")) path = "oak_log";
            var expected = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(path));
            for (var axis : Direction.Axis.values()) {
                var original = block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
                var replacement = policy.replaceGeneratedBlock(original);
                helper.assertTrue(replacement.is(expected) && replacement.getValue(RotatedPillarBlock.AXIS) == axis,
                        "Worldgen must replace removed wood with its ordinary log/stem and retain its axis: " + original);
            }
        }
        for (var target : policy.blockReplacements().values()) {
            helper.assertTrue(!ReduxContentRemovalPolicy.INSTANCE.removesBlock(BuiltInRegistries.BLOCK.get(target)),
                    "Worldgen replacement must not introduce another removed block: " + target);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void axesCannotStripButCanStillScrapeAndUnwax(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        for (var block : List.of(Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.JUNGLE_LOG,
                Blocks.ACACIA_LOG, Blocks.DARK_OAK_LOG, Blocks.MANGROVE_LOG, Blocks.CHERRY_LOG,
                Blocks.CRIMSON_STEM, Blocks.WARPED_STEM, Blocks.BAMBOO_BLOCK, com.haugen.redux.content.wood.WoodContent.CYPRESS.log)) {
            var state = block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
            helper.getLevel().setBlock(pos, state, 3);
            helper.assertTrue(!axe.useOn(context).consumesAction() && helper.getLevel().getBlockState(pos).equals(state),
                    "An axe must not create a removed stripped variant from " + block);
        }
        helper.assertTrue(axe.getDamageValue() == 0, "Blocked stripping must not consume axe durability");
        for (var block : List.of(Blocks.EXPOSED_COPPER, Blocks.WAXED_COPPER_BLOCK)) {
            helper.getLevel().setBlock(pos, block.defaultBlockState(), 3);
            helper.assertTrue(axe.useOn(context).consumesAction() && helper.getLevel().getBlockState(pos).is(Blocks.COPPER_BLOCK),
                    "Axes must retain copper scraping and unwaxing");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void hangingSignsRemainCraftableWithOrdinaryLogs(GameTestHelper helper) {
        for (String family : List.of("oak", "spruce", "birch", "dark_oak", "mangrove", "cherry", "crimson", "warped", "bamboo")) {
            String source = family.equals("bamboo") ? "bamboo_block"
                    : family.equals("crimson") || family.equals("warped") ? family + "_stem" : family + "_log";
            var log = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(source));
            var input = CraftingInput.of(3, 3, List.of(new ItemStack(Items.CHAIN), ItemStack.EMPTY, new ItemStack(Items.CHAIN),
                    new ItemStack(log), new ItemStack(log), new ItemStack(log), new ItemStack(log), new ItemStack(log), new ItemStack(log)));
            var id = ResourceLocation.withDefaultNamespace(family + "_hanging_sign");
            var holder = helper.getLevel().getRecipeManager().byKey(id);
            helper.assertTrue(holder.isPresent(), "Hanging sign recipe was removed instead of updated: " + id);
            var recipe = (CraftingRecipe) holder.orElseThrow().value();
            helper.assertTrue(recipe.matches(input, helper.getLevel()), "Hanging sign must accept ordinary logs/stems: " + id);
            var result = recipe.assemble(input, helper.getLevel().registryAccess());
            helper.assertTrue(result.is(BuiltInRegistries.ITEM.get(id)) && result.getCount() == 6,
                    "Hanging sign crafting must retain its original output");
        }
        helper.succeed();
    }
}
