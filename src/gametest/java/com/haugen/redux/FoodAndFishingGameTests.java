package com.haugen.redux;

import com.haugen.redux.content.food.FoodCatalog;
import com.haugen.redux.content.food.MealHealing;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.component.DataComponents;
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
        helper.assertTrue(player.getFoodData().getFoodLevel() == 9, "Food level must stay above the sprint threshold");
        helper.assertTrue(player.getHealth() == 10, "Exhaustion must neither starve nor naturally heal the player");
        helper.assertTrue(new ItemStack(Items.APPLE).get(DataComponents.FOOD).canAlwaysEat(), "Meals must be edible at full hunger");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void repeatedMealsRetainTheirHealingAndConsumption(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(5);
        var apples = new ItemStack(Items.APPLE, 2);
        apples.finishUsingItem(helper.getLevel(), player);
        apples.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(apples.isEmpty(), "Survival eating consumes both meals");
        var healing = ((MealHealing.Access) player).redux$mealHealing();
        for (int i = 0; i < 24; i++) healing.tick(player);
        helper.assertTrue(player.getHealth() == 9, "Two apples must each restore two health points, without overwriting the first meal");
        helper.assertTrue(!player.hasEffect(MobEffects.REGENERATION), "Food healing must not overwrite an intrinsic regeneration effect");
        var next = new ItemStack(Items.APPLE);
        next.finishUsingItem(helper.getLevel(), player);
        for (int i = 0; i < 6; i++) healing.tick(player);
        next = new ItemStack(Items.APPLE);
        next.finishUsingItem(helper.getLevel(), player);
        for (int i = 0; i < 6; i++) healing.tick(player);
        helper.assertTrue(player.getHealth() == 10, "A later meal must retain its own healing cadence");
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
    public void everyImportedRecipeAndFoodLoads(GameTestHelper helper) {
        helper.assertTrue(!FoodCatalog.recipes().isEmpty(), "The typed recipe catalog must be populated");
        for (var recipe : FoodCatalog.recipes()) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(recipe.id()).isPresent(), "Recipe did not load: " + recipe.id());
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(MinecraftRedux.id("recipes/" + recipe.id().getPath())) != null,
                    "Recipe must unlock in the recipe book: " + recipe.id());
        }
        for (var element : FoodCatalog.DATA.getAsJsonArray("foods")) {
            var definition = element.getAsJsonObject();
            var id = ResourceLocation.parse(definition.get("id").getAsString());
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Food or fish was not registered: " + id);
            if (com.haugen.redux.content.removal.ReduxContentRemovalPolicy.INSTANCE.removesItem(new ItemStack(BuiltInRegistries.ITEM.get(id)))) continue;
            if (!definition.get("edible").getAsBoolean()) continue;
            var stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
            helper.assertTrue(stack.has(DataComponents.FOOD), "Missing food properties for " + id);
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setHealth(1);
            stack.finishUsingItem(helper.getLevel(), player);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void regionalFishingTablesProduceRegisteredCatches(GameTestHelper helper) {
        var params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        helper.assertTrue(FoodCatalog.regions().size() == 12, "Every region must be explicitly declared");
        for (var region : FoodCatalog.regions()) {
            String name = region.id().toString();
            var key = ResourceKey.create(Registries.LOOT_TABLE, region.id());
            var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
            for (int i = 0; i < 8; i++) {
                var catches = table.getRandomItems(params);
                helper.assertTrue(catches.size() == 1 && !catches.getFirst().isEmpty(), "Missing fish or regional table: " + name);
            }
        }
        for (var fish : FoodCatalog.fishes()) {
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(fish.item()), "Fish IDs must resolve without name guessing");
        }
        var axolotl = FoodCatalog.regions().stream().flatMap(region -> region.catches().stream())
                .filter(catchDefinition -> catchDefinition.item().equals(ResourceLocation.withDefaultNamespace("axolotl_bucket"))).findFirst().orElseThrow();
        helper.assertTrue(axolotl.biome().orElseThrow().equals(ResourceLocation.withDefaultNamespace("lush_caves")),
                "Axolotl catches must preserve their lush-cave restriction");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mainFishingTableFallsBackAndGuideHasEveryRegion(GameTestHelper helper) {
        var params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        var key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("gameplay/fishing/fish"));
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
        for (int i = 0; i < 16; i++) helper.assertTrue(!table.getRandomItems(params).isEmpty(), "Fishing must produce catches even in unlisted biomes");
        var book = new ItemStack(com.haugen.redux.content.food.FishingContent.almanac);
        helper.assertTrue(book.get(DataComponents.WRITTEN_BOOK_CONTENT).pages().size() == 13, "The guide must cover all twelve fishing regions");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void genericCookedFishWorkInPreparedDishes(GameTestHelper helper) {
        var recipe = (net.minecraft.world.item.crafting.CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(MinecraftRedux.id("food/crafting/fish_and_chips")).orElseThrow().value();
        for (var name : List.of("cooked_fish", "cooked_large_fish")) {
            var fish = BuiltInRegistries.ITEM.get(MinecraftRedux.id(name));
            var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 2, List.of(
                    new ItemStack(Items.BAKED_POTATO), new ItemStack(fish),
                    new ItemStack(BuiltInRegistries.ITEM.get(MinecraftRedux.id("flour"))),
                    new ItemStack(BuiltInRegistries.ITEM.get(MinecraftRedux.id("oil")))));
            helper.assertTrue(recipe.matches(input, helper.getLevel()), "Both generic cooked fish must work in fish and chips");
        }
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
        var policy = com.haugen.redux.content.removal.ReduxContentRemovalPolicy.INSTANCE;
        for (var item : List.of(Items.COOKED_COD, Items.COOKED_SALMON)) {
            helper.assertTrue(policy.removesItem(new ItemStack(item)), "Species-specific cooked fish must be removed");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void largeCookedFishHasGreaterFoodBenefit(GameTestHelper helper) {
        int[] restored = new int[2];
        int i = 0;
        for (String name : List.of("cooked_fish", "cooked_large_fish")) {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setHealth(2);
            new ItemStack(BuiltInRegistries.ITEM.get(MinecraftRedux.id(name))).finishUsingItem(helper.getLevel(), player);
            for (int tick = 0; tick < 60; tick++) ((MealHealing.Access) player).redux$mealHealing().tick(player);
            restored[i++] = (int) player.getHealth() - 2;
        }
        helper.assertTrue(restored[0] == 4 && restored[1] == 5, "Large fish must retain its stronger meal healing benefit");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nativeReduxFoodsHealAndRespectHunger(GameTestHelper helper) {
        var foods = Map.of("grapes", 2, "cooked_egg", 3,
                "lizard_tail", 1, "cooked_lizard_tail", 4);
        for (var entry : foods.entrySet()) {
            var item = BuiltInRegistries.ITEM.get(MinecraftRedux.id(entry.getKey()));
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setHealth(2);
            player.getFoodData().setFoodLevel(20);
            var stack = new ItemStack(item, 2);
            helper.assertTrue(stack.get(DataComponents.FOOD).canAlwaysEat(), "Food must be usable at full hunger: " + entry.getKey());
            stack.finishUsingItem(helper.getLevel(), player);
            helper.assertTrue(stack.getCount() == 1, "Eating must consume one item: " + entry.getKey());
            var meals = ((MealHealing.Access) player).redux$mealHealing();
            for (int tick = 0; tick < 60; tick++) meals.tick(player);
            helper.assertTrue(player.getHealth() == 2 + entry.getValue(), "Wrong healing for " + entry.getKey());
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200));
            stack.finishUsingItem(helper.getLevel(), player);
            for (int tick = 0; tick < 60; tick++) meals.tick(player);
            helper.assertTrue(player.getHealth() == 2 + entry.getValue(), "Hunger must block meal healing for " + entry.getKey());
        }
        for (var item : BuiltInRegistries.ITEM) {
            var stack = new ItemStack(item);
            if (stack.has(DataComponents.FOOD) && !com.haugen.redux.content.removal.ReduxContentRemovalPolicy.INSTANCE.removesItem(stack)) {
                helper.assertTrue(com.haugen.redux.content.food.FoodContent.hasFoodFunction(item),
                        "Edible item has no healing or effect handler: " + BuiltInRegistries.ITEM.getKey(item));
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void removedMealsAreUnavailableAndDairyUsesMilkBuckets(GameTestHelper helper) {
        var policy = com.haugen.redux.content.removal.ReduxContentRemovalPolicy.INSTANCE;
        for (var name : List.of("latke", "molasses", "milk_bottle", "pale_fish", "charred_fish", "charred_meat", "charred_potato",
                "cooked_bass", "cooked_catfish", "cooked_pufferfish")) {
            var id = MinecraftRedux.id(name);
            helper.assertTrue(!BuiltInRegistries.ITEM.containsKey(id), "Removed item must not be registered: " + name);
            helper.assertTrue(!policy.items().contains(id), "Deleted Redux items must not generate removal assets: " + name);
            for (var food : FoodCatalog.DATA.getAsJsonArray("foods")) {
                helper.assertTrue(!food.getAsJsonObject().get("id").getAsString().equals(id.toString()), "Removed item must not return through datagen: " + name);
            }
        }
        for (var fish : FoodCatalog.DATA.getAsJsonArray("fishes")) {
            helper.assertTrue(!fish.getAsJsonObject().get("id").getAsString().equals("minecraft-redux:pale_fish"), "Creaking Fish must leave the fishing guide");
        }
        for (var id : policy.recipes()) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isEmpty(), "Removed recipe must not load: " + id);
        }
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(
                new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.SUGAR), new ItemStack(Items.BROWN_MUSHROOM)));
        var recipe = (net.minecraft.world.item.crafting.CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(MinecraftRedux.id("food/crafting/cheese")).orElseThrow().value();
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "Cheese must use a milk bucket");
        helper.assertTrue(recipe.getRemainingItems(input).getFirst().is(Items.BUCKET), "Dairy crafting must return the empty bucket");
        helper.succeed();
    }
}
