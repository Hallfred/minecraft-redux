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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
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
                    properties.component(DataComponents.POTION_CONTENTS, potion).stacksTo(16);
                    item = ReduxItems.register(id.getPath(), new SplashPotionItem(properties));
                } else item = ReduxItems.register(id.getPath(), new MealItem(properties, definition.has("drink") && definition.get("drink").getAsBoolean()));
                ADDED.add(item);
            }
            DEFINITIONS.put(item, definition);
        }
        // Existing species-specific cooking recipes remain equivalent to cooked large fish.
        DEFINITIONS.put(ReduxItems.COOKED_BASS, DEFINITIONS.get(Items.COOKED_SALMON));
        DEFINITIONS.put(ReduxItems.COOKED_CATFISH, DEFINITIONS.get(Items.COOKED_SALMON));
        DefaultItemComponentEvents.MODIFY.register(context -> {
            for (Item item : BuiltInRegistries.ITEM) {
                JsonObject definition = DEFINITIONS.get(item);
                if (definition != null && definition.get("edible").getAsBoolean()) {
                    context.modify(item, builder -> builder.set(DataComponents.FOOD, properties(definition)));
                } else if (definition == null && item.components().has(DataComponents.FOOD)) {
                    FoodProperties original = item.components().get(DataComponents.FOOD);
                    FALLBACK_HEALING.put(item, Math.max(1, original.nutrition() / 2));
                    FoodProperties adjusted = new FoodProperties(0, 0, true, original.eatSeconds(), original.usingConvertsTo(), original.effects());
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
        return new FoodProperties(0, 0, true, definition.get("seconds").getAsFloat(), remainder, List.of());
    }

    public static void consume(LivingEntity entity, ItemStack stack) {
        if (entity.level().isClientSide) return;
        JsonObject definition = DEFINITIONS.get(stack.getItem());
        if (definition == null) {
            ((MealHealing.Access) entity).redux$mealHealing().add(FALLBACK_HEALING.getOrDefault(stack.getItem(), 1));
            return;
        }
        for (JsonElement element : definition.getAsJsonArray("effects")) {
            JsonObject action = element.getAsJsonObject();
            if (action.has("probability") && entity.getRandom().nextFloat() >= action.get("probability").getAsFloat()) continue;
            switch (action.get("type").getAsString()) {
                case "minecraft:clear_all_effects" -> {
                    entity.removeAllEffects();
                    ((MealHealing.Access) entity).redux$mealHealing().clear();
                }
                case "minecraft:remove_effects" -> {
                    for (var effect : List.copyOf(entity.getActiveEffects()))
                        if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) entity.removeEffect(effect.getEffect());
                }
                case "minecraft:apply_effects" -> {
                    for (JsonElement effect : action.getAsJsonArray("effects")) {
                        var value = effect.getAsJsonObject();
                        var instance = MobEffectInstance.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, value).getOrThrow();
                        if (value.get("id").getAsString().equals("minecraft:regeneration") && instance.getAmplifier() >= 2
                                && value.has("show_icon") && !value.get("show_icon").getAsBoolean())
                            ((MealHealing.Access) entity).redux$mealHealing().add(instance.getDuration() / Math.max(1, 50 >> instance.getAmplifier()), Math.max(1, 50 >> instance.getAmplifier()));
                        else entity.addEffect(instance);
                    }
                }
                // ChorusFruitItem already performs its native teleport after consumption.
                case "minecraft:teleport_randomly" -> { }
                default -> throw new IllegalStateException("Unsupported food effect: " + action);
            }
        }
    }

    private static final class MealItem extends Item {
        private final boolean drink;
        private MealItem(Properties properties, boolean drink) { super(properties); this.drink = drink; }
        @Override public UseAnim getUseAnimation(ItemStack stack) { return drink ? UseAnim.DRINK : super.getUseAnimation(stack); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            var definition = DEFINITIONS.get(this);
            if (definition == null) return;
            if (definition.has("fish")) lines.add(Component.literal("★".repeat(definition.get("fish").getAsInt())).withStyle(net.minecraft.ChatFormatting.GOLD));
            for (var action : definition.getAsJsonArray("effects")) {
                JsonObject value = action.getAsJsonObject();
                if (value.get("type").getAsString().equals("minecraft:clear_all_effects")) lines.add(Component.translatable("tooltip.minecraft-redux.cleanse_all"));
                if (value.get("type").getAsString().equals("minecraft:remove_effects")) lines.add(Component.translatable("tooltip.minecraft-redux.cleanse_harmful"));
                if (value.has("effects") && value.get("effects").isJsonArray()) for (var effect : value.getAsJsonArray("effects")) {
                    var e = effect.getAsJsonObject();
                    var instance = MobEffectInstance.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, e).getOrThrow();
                    if (instance.getAmplifier() >= 2 && e.has("show_icon") && !e.get("show_icon").getAsBoolean())
                        lines.add(Component.translatable("tooltip.minecraft-redux.healing", (instance.getDuration() / Math.max(1, 50 >> instance.getAmplifier())) / 2.0F).withStyle(net.minecraft.ChatFormatting.RED));
                    else lines.add(Component.translatable(instance.getDescriptionId()).append(" " + (instance.getAmplifier()+1) + " (" + instance.getDuration()/20 + "s)"));
                }
            }
        }
    }

    private FoodContent() {}
}
