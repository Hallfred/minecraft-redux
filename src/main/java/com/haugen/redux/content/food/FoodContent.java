// SPDX-License-Identifier: CC-BY-NC-SA-4.0
package com.haugen.redux.content.food;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxItems;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.GameRules;
import java.util.*;

public final class FoodContent {
    private static final Map<Item, JsonObject> DEFINITIONS = new IdentityHashMap<>();
    private static final Map<Item, Integer> FALLBACK_HEALING = new IdentityHashMap<>();
    private static final List<Item> ADDED = new ArrayList<>();

    /** Registers food data and server-side healing behavior. */
    public static void register() {
        for (JsonElement element : FoodCatalog.DATA.getAsJsonArray("foods")) {
            JsonObject definition = element.getAsJsonObject();
            ResourceLocation id = ResourceLocation.parse(definition.get("id").getAsString());
            Item item;
            if (BuiltInRegistries.ITEM.containsKey(id)) item = BuiltInRegistries.ITEM.get(id);
            else {
                var properties = new Item.Properties();
                if (definition.get("edible").getAsBoolean()) properties.food(properties(definition));
                if (definition.has("splash")) {
                    var potion = PotionContents.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, definition.get("splash")).getOrThrow();
                    properties.component(DataComponents.POTION_CONTENTS, potion)
                            .component(DataComponents.HIDE_ADDITIONAL_TOOLTIP, net.minecraft.util.Unit.INSTANCE).stacksTo(16);
                    item = ReduxItems.register(id.getPath(), new SplashPotionItem(properties));
                } else item = ReduxItems.register(id.getPath(), new MealItem(properties, definition.has("drink") && definition.get("drink").getAsBoolean()));
                ADDED.add(item);
            }
            DEFINITIONS.put(item, definition);
        }
        DefaultItemComponentEvents.MODIFY.register(context -> {
            for (Item item : BuiltInRegistries.ITEM) {
                JsonObject definition = DEFINITIONS.get(item);
                if (definition != null && definition.get("edible").getAsBoolean()) {
                    FoodProperties original = item.components().get(DataComponents.FOOD);
                    if (original != null && original.nutrition() > 0)
                        FALLBACK_HEALING.put(item, Math.max(1, original.nutrition() / 2));
                    context.modify(item, builder -> builder.set(DataComponents.FOOD, properties(definition)));
                } else if (definition == null && item.components().has(DataComponents.FOOD)) {
                    FoodProperties original = item.components().get(DataComponents.FOOD);
                    FALLBACK_HEALING.put(item, Math.max(1, original.nutrition() / 2));
                    FoodProperties adjusted = new FoodProperties(0, 0, false, original.eatSeconds(), original.usingConvertsTo(), List.of());
                    context.modify(item, builder -> builder.set(DataComponents.FOOD, adjusted));
                }
            }
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> ADDED.forEach(entries::accept));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> server.getGameRules()
                .getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, server));
        MinecraftRedux.LOGGER.info("Registered Matcha food and fishing: {} added items", ADDED.size());
    }

    private static FoodProperties properties(JsonObject definition) {
        Optional<ItemStack> remainder = definition.has("remainder")
                ? Optional.of(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(definition.get("remainder").getAsString()))))
                : Optional.empty();
        return new FoodProperties(0, 0, false, definition.get("seconds").getAsFloat(), remainder, List.of());
    }

    public static void consume(LivingEntity entity, ItemStack stack) {
        if (entity.level().isClientSide) return;
        if (stack.is(Items.CAKE)) {
            ((MealHealing.Access) entity).redux$mealHealing().add(1);
            return;
        }
        Integer nutritionHealing = FALLBACK_HEALING.get(stack.getItem());
        if (nutritionHealing != null) {
            ((MealHealing.Access) entity).redux$mealHealing().add(nutritionHealing);
            return;
        }
        JsonObject definition = DEFINITIONS.get(stack.getItem());
        if (definition == null) {
            ((MealHealing.Access) entity).redux$mealHealing().add(FALLBACK_HEALING.getOrDefault(stack.getItem(), 1));
            return;
        }
        for (JsonElement element : definition.getAsJsonArray("effects")) {
            JsonObject action = element.getAsJsonObject();
            if (!action.get("type").getAsString().equals("minecraft:apply_effects")) continue;
            if (action.has("probability") && entity.getRandom().nextFloat() >= action.get("probability").getAsFloat()) continue;
            for (JsonElement effect : action.getAsJsonArray("effects")) {
                var value = effect.getAsJsonObject();
                if (!value.get("id").getAsString().equals("minecraft:regeneration")) continue;
                var instance = MobEffectInstance.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, value).getOrThrow();
                applyHealingEffect(entity, instance);
            }
        }
    }

    public static boolean applyHealingEffect(LivingEntity entity, MobEffectInstance effect) {
        if (!effect.is(MobEffects.REGENERATION)) return false;
        int interval = Math.max(1, 50 >> effect.getAmplifier());
        if (!entity.level().isClientSide)
            ((MealHealing.Access) entity).redux$mealHealing().add(effect.getDuration() / interval, interval);
        return true;
    }

    private static final class MealItem extends Item {
        private final boolean drink;
        private MealItem(Properties properties, boolean drink) { super(properties); this.drink = drink; }
        @Override public UseAnim getUseAnimation(ItemStack stack) { return drink ? UseAnim.DRINK : super.getUseAnimation(stack); }

    }

    private FoodContent() {}
}
