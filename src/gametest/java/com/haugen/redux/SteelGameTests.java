package com.haugen.redux;

import com.haugen.redux.content.steel.SteelContent;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import java.util.List;

public class SteelGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void mattockCombinesMiningAndAxeInteractions(GameTestHelper helper) {
        var stack = new ItemStack(SteelContent.MATTOCK);
        for (var block : List.of(Blocks.STONE, Blocks.IRON_ORE, Blocks.DIAMOND_ORE, Blocks.OAK_LOG, Blocks.OAK_PLANKS)) {
            helper.assertTrue(stack.getDestroySpeed(block.defaultBlockState()) == 6, "Mattock must mine quickly: " + block);
            helper.assertTrue(stack.isCorrectToolForDrops(block.defaultBlockState()), "Mattock must harvest: " + block);
        }
        helper.assertTrue(!stack.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "Mattock must respect iron-level mining limits");
        helper.assertTrue(SteelContent.MATTOCK.isValidRepairItem(stack, new ItemStack(SteelContent.INGOT)), "Steel repairs a mattock");
        helper.assertTrue(!SteelContent.MATTOCK.isValidRepairItem(stack, new ItemStack(Items.IRON_INGOT)), "Iron cannot repair a steel mattock");
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, Blocks.OAK_LOG);
        var pos = helper.absolutePos(relative);
        var hit = new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), net.minecraft.core.Direction.UP, pos, false);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.OAK_LOG), "Mattock must respect Redux's disabled log stripping");
        helper.setBlock(relative, Blocks.EXPOSED_COPPER);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.COPPER_BLOCK), "Mattock must scrape copper like an axe");
        helper.assertTrue(stack.getDamageValue() == 1, "Scraping must consume durability");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void compoundBowDrawsSlowerAndShootsFarther(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        player.getInventory().setItem(9, new ItemStack(Items.ARROW, 10));
        var vanilla = new ItemStack(Items.BOW);
        var compound = new ItemStack(SteelContent.COMPOUND_BOW);
        var normalArrow = fire(helper, player, vanilla, 20);
        var partialArrow = fire(helper, player, compound, 20);
        var fullArrow = fire(helper, player, compound, 30);
        helper.assertTrue(normalArrow.isCritArrow() && !partialArrow.isCritArrow() && fullArrow.isCritArrow(), "Compound bow must take 30 ticks, versus vanilla's 20, to fully draw");
        double normalSpeed = normalArrow.getDeltaMovement().length();
        double fullSpeed = fullArrow.getDeltaMovement().length();
        helper.assertTrue(fullSpeed > normalSpeed * 1.4 && fullSpeed < normalSpeed * 1.6, "Fully drawn compound arrows must be 50% faster for a flatter trajectory and greater range");
        helper.assertTrue(partialArrow.getDeltaMovement().length() < fullSpeed, "Partial draw must launch weaker arrows");
        helper.assertTrue(compound.getDamageValue() == 2, "Each compound bow shot consumes durability");
        helper.assertTrue(player.getInventory().countItem(Items.ARROW) == 7, "Each survival shot consumes one arrow");
        helper.assertTrue(SteelContent.COMPOUND_BOW.isValidRepairItem(compound, new ItemStack(SteelContent.INGOT)), "Steel repairs the compound bow");
        helper.succeed();
    }

    private net.minecraft.world.entity.projectile.AbstractArrow fire(GameTestHelper helper, net.minecraft.world.entity.player.Player player,
            ItemStack bow, int ticks) {
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bow);
        player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        var bounds = player.getBoundingBox().inflate(8);
        var before = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, bounds);
        bow.getItem().releaseUsing(bow, helper.getLevel(), player, bow.getUseDuration(player) - ticks);
        player.stopUsingItem();
        return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, bounds).stream()
                .filter(arrow -> arrow.getOwner() == player && !before.contains(arrow)).findFirst().orElseThrow();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mattockAndCompoundBowRecipesLoad(GameTestHelper helper) {
        var steel = SteelContent.INGOT;
        var nugget = SteelContent.NUGGET;
        var stick = Items.STICK;
        var string = Items.STRING;
        var inputs = List.of(
                CraftingInput.of(3, 3, List.of(new ItemStack(steel), new ItemStack(steel), new ItemStack(steel),
                        new ItemStack(steel), new ItemStack(stick), ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(stick), ItemStack.EMPTY)),
                CraftingInput.of(3, 3, List.of(new ItemStack(nugget), new ItemStack(stick), new ItemStack(string),
                        new ItemStack(stick), new ItemStack(steel), new ItemStack(string), new ItemStack(nugget), new ItemStack(stick), new ItemStack(string))));
        var results = List.of(SteelContent.MATTOCK, SteelContent.COMPOUND_BOW);
        for (int i = 0; i < inputs.size(); i++) {
            var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, inputs.get(i), helper.getLevel()).orElseThrow();
            helper.assertTrue(recipe.value().getResultItem(helper.getLevel().registryAccess()).is(results.get(i)), "Specialised tool recipe must produce the right item");
            var mirrored = new java.util.ArrayList<ItemStack>();
            for (int row = 0; row < 3; row++) for (int col = 2; col >= 0; col--) mirrored.add(inputs.get(i).getItem(row * 3 + col));
            helper.assertTrue(recipe.value().matches(CraftingInput.of(3, 3, mirrored), helper.getLevel()), "Tool recipe must accept a mirrored layout");
        }
        helper.succeed();
    }

    private AbstractFurnaceBlockEntity furnace(GameTestHelper helper, boolean blast) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, blast ? Blocks.BLAST_FURNACE : Blocks.FURNACE);
        return (AbstractFurnaceBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    private void tick(GameTestHelper helper, AbstractFurnaceBlockEntity furnace, int count) {
        for (int i = 0; i < count; i++) AbstractFurnaceBlockEntity.serverTick(helper.getLevel(),
                furnace.getBlockPos(), helper.getLevel().getBlockState(furnace.getBlockPos()), furnace);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void steelRequiresBlastFurnaceAndCharcoal(GameTestHelper helper) {
        var furnace = furnace(helper, true);
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT));
        for (var fuel : List.of(Items.COAL, Items.OAK_PLANKS, Items.LAVA_BUCKET)) {
            furnace.setItem(1, new ItemStack(fuel));
            tick(helper, furnace, 110);
            helper.assertTrue(furnace.getItem(2).isEmpty(), "Steel must reject " + fuel);
            helper.assertTrue(furnace.getItem(1).getCount() == 1, "Invalid steel fuel must not be consumed");
        }
        furnace.setItem(1, new ItemStack(Items.CHARCOAL));
        tick(helper, furnace, 110);
        helper.assertTrue(furnace.getItem(2).is(SteelContent.INGOT), "Charcoal must produce steel");
        helper.assertTrue(furnace.getItem(0).isEmpty(), "Blasting must consume iron");
        var regular = furnace(helper, false);
        regular.setItem(0, new ItemStack(Items.IRON_INGOT));
        regular.setItem(1, new ItemStack(Items.CHARCOAL));
        tick(helper, regular, 220);
        helper.assertTrue(regular.getItem(2).isEmpty(), "A regular furnace cannot produce steel");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void burningFuelSurvivesSlotChangesAndReload(GameTestHelper helper) {
        var furnace = furnace(helper, true);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON));
        furnace.setItem(1, new ItemStack(Items.COAL));
        tick(helper, furnace, 1);
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT));
        furnace.setItem(1, new ItemStack(Items.CHARCOAL));
        tick(helper, furnace, 110);
        helper.assertTrue(furnace.getItem(2).isEmpty(), "Adding charcoal cannot turn burning coal into steel fuel");

        furnace = furnace(helper, true);
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT, 2));
        furnace.setItem(1, new ItemStack(Items.CHARCOAL));
        tick(helper, furnace, 40);
        furnace.setItem(1, new ItemStack(Items.COAL));
        var saved = furnace.saveWithoutMetadata(helper.getLevel().registryAccess());
        furnace.loadWithComponents(saved, helper.getLevel().registryAccess());
        tick(helper, furnace, 170);
        helper.assertTrue(furnace.getItem(2).is(SteelContent.INGOT) && furnace.getItem(2).getCount() == 2,
                "Burning charcoal must keep producing steel after fuel slot changes and reload");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void specialisedToolsRequireSteel(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        var shears = manager.byKey(ResourceLocation.withDefaultNamespace("shears")).orElseThrow();
        var flint = manager.byKey(ResourceLocation.withDefaultNamespace("flint_and_steel")).orElseThrow();
        for (var metal : List.of(Items.IRON_INGOT, SteelContent.INGOT)) {
            var shearsInput = CraftingInput.of(2, 2, List.of(ItemStack.EMPTY, new ItemStack(metal), new ItemStack(metal), ItemStack.EMPTY));
            var flintInput = CraftingInput.of(2, 1, List.of(new ItemStack(Items.FLINT), new ItemStack(metal)));
            boolean steel = metal == SteelContent.INGOT;
            helper.assertTrue(((net.minecraft.world.item.crafting.CraftingRecipe) shears.value()).matches(shearsInput, helper.getLevel()) == steel,
                    "Shears must require steel instead of iron");
            helper.assertTrue(((net.minecraft.world.item.crafting.CraftingRecipe) flint.value()).matches(flintInput, helper.getLevel()) == steel,
                    "Flint and steel must require steel instead of iron");
        }
        helper.assertTrue(manager.getRecipeFor(RecipeType.CRAFTING,
                CraftingInput.of(3, 3, java.util.Collections.nCopies(9, new ItemStack(SteelContent.NUGGET))), helper.getLevel())
                .orElseThrow().value().getResultItem(helper.getLevel().registryAccess()).is(SteelContent.INGOT), "Nine nuggets must form an ingot");
        helper.succeed();
    }
}
