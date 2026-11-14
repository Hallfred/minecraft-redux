package com.haugen.redux;

import com.haugen.redux.content.food.FoodCatalog;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public class FoodAndFishingGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void hungerCannotCauseStarvationOrNaturalHealing(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(10);
        player.getFoodData().setFoodLevel(0);
        player.getFoodData().setExhaustion(40);
        for (int i = 0; i < 200; i++) player.getFoodData().tick(player);
        helper.assertTrue(player.getFoodData().getFoodLevel() > 6, "Food level must stay above the sprint threshold");
        helper.assertTrue(player.getHealth() == 10, "Exhaustion must neither starve nor naturally heal the player");
        player.getFoodData().setFoodLevel(20);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
        helper.assertTrue(Items.APPLE.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND)
                .getResult().consumesAction(), "Meals must be usable at full hunger");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void repeatedMealsRetainTheirHealingAndConsumption(GameTestHelper helper) {
        var player = mealPlayer(helper);
        var control = mealPlayer(helper);
        new ItemStack(Items.APPLE).finishUsingItem(helper.getLevel(), control);
        var apples = new ItemStack(Items.APPLE, 2);
        apples.finishUsingItem(helper.getLevel(), player);
        apples.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(apples.isEmpty(), "Survival eating consumes both meals");
        for (int i = 0; i < 200; i++) { player.tick(); control.tick(); }
        float singleMeal = control.getHealth() - 5;
        helper.assertTrue(singleMeal > 0 && player.getHealth() - 5 == singleMeal * 2,
                "Eating twice must retain both meals' healing through the normal player tick");
        helper.assertTrue(!player.hasEffect(MobEffects.REGENERATION), "Food healing must not overwrite an intrinsic regeneration effect");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void hungerBlocksHealingAndMilkReturnsItsBucket(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(5);
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200));
        player.heal(5);
        helper.assertTrue(player.getHealth() == 5, "Hunger must prevent healing");
        var milk = new ItemStack(Items.MILK_BUCKET);
        var remainder = milk.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(remainder.is(Items.BUCKET), "Drinking milk returns its bucket");
        helper.assertTrue(!player.hasEffect(MobEffects.HUNGER), "Milk must cleanse hunger");
        player.heal(2);
        helper.assertTrue(player.getHealth() == 7, "Healing must resume after cleansing");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void regionalFishingTablesProduceRegisteredCatches(GameTestHelper helper) {
        var params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        for (var region : FoodCatalog.regions()) {
            String name = region.id().toString();
            var key = ResourceKey.create(Registries.LOOT_TABLE, region.id());
            var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
            for (int i = 0; i < 8; i++) {
                var catches = table.getRandomItems(params);
                helper.assertTrue(catches.size() == 1 && !catches.getFirst().isEmpty(), "Missing fish or regional table: " + name);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void unlistedBiomesStillProduceFishingCatches(GameTestHelper helper) {
        var params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        var key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("gameplay/fishing/fish"));
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
        for (int i = 0; i < 16; i++) helper.assertTrue(!table.getRandomItems(params).isEmpty(), "Fishing must produce catches even in unlisted biomes");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyFishCooksAccordingToItsSize(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        for (var element : FoodCatalog.DATA.getAsJsonArray("fishes")) {
            var fish = element.getAsJsonObject();
            var id = ResourceLocation.parse(fish.get("id").getAsString());
            if (id.getPath().endsWith("_bucket")) continue; // The catch catalog also includes axolotls.
            var raw = new ItemStack(BuiltInRegistries.ITEM.get(id));
            boolean large = fish.get("large").getAsBoolean();
            var result = BuiltInRegistries.ITEM.get(MinecraftRedux.id(large ? "cooked_large_fish" : "cooked_fish"));
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(raw);
            for (var type : List.of(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                    net.minecraft.world.item.crafting.RecipeType.SMOKING, net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING)) {
                var matches = manager.getAllRecipesFor(type).stream().filter(recipe -> recipe.value().matches(input, helper.getLevel())).toList();
                helper.assertTrue(!matches.isEmpty(), "Missing " + type + " recipe for " + id);
                for (var recipe : matches) helper.assertTrue(recipe.value().getResultItem(helper.getLevel().registryAccess()).is(result),
                        "Every " + type + " recipe for " + id + " must yield its generic size category");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void largeCookedFishHasGreaterFoodBenefit(GameTestHelper helper) {
        int[] restored = new int[2];
        int i = 0;
        for (String name : List.of("cooked_fish", "cooked_large_fish")) {
            var player = mealPlayer(helper);
            new ItemStack(BuiltInRegistries.ITEM.get(MinecraftRedux.id(name))).finishUsingItem(helper.getLevel(), player);
            for (int tick = 0; tick < 200; tick++) player.tick();
            restored[i++] = (int) player.getHealth() - 5;
        }
        helper.assertTrue(restored[0] > 0 && restored[1] > restored[0], "Large fish must have greater healing benefit");
        helper.succeed();
    }

    private static net.minecraft.world.entity.player.Player mealPlayer(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        player.setHealth(5);
        player.setNoGravity(true);
        return player;
    }

}
