package com.haugen.redux.content.removal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * One source of truth for DataGen and runtime. Does not unregister vanilla content.
 */
public final class ReduxContentRemovalPolicy {
    public static final String RESOURCE = "/redux/content-removal.json";
    public static final ReduxContentRemovalPolicy INSTANCE = load();

    private final Set<ResourceLocation> entities;
    private final Set<ResourceLocation> items;
    private final Set<ResourceLocation> blocks;
    private final Set<ResourceLocation> recipes;
    private final Set<ResourceLocation> lootTables;
    private final boolean disableRecipesUsingRemovedItems;

    public ReduxContentRemovalPolicy(JsonObject json) {
        Set<String> allowed = Set.of("entities", "items", "blocks", "recipes", "loot_tables",
                "disable_recipes_using_removed_items");
        for (String key : json.keySet()) {
            if (!allowed.contains(key)) throw new IllegalArgumentException("Unknown content-removal key: " + key);
        }
        entities = readIds(json, "entities");
        items = readIds(json, "items");
        blocks = readIds(json, "blocks");
        recipes = readIds(json, "recipes");
        lootTables = readIds(json, "loot_tables");
        JsonElement flag = json.get("disable_recipes_using_removed_items");
        if (flag != null && (!flag.isJsonPrimitive() || !flag.getAsJsonPrimitive().isBoolean())) {
            throw new IllegalArgumentException("disable_recipes_using_removed_items must be a boolean");
        }
        disableRecipesUsingRemovedItems = flag == null || flag.getAsBoolean();
    }

    private static ReduxContentRemovalPolicy load() {
        try (InputStream stream = ReduxContentRemovalPolicy.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) throw new IllegalStateException("Missing " + RESOURCE);
            return new ReduxContentRemovalPolicy(JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot read Redux content-removal.json: " + exception.getMessage(), exception);
        }
    }

    private static Set<ResourceLocation> readIds(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonArray()) {
            throw new IllegalArgumentException(key + " must be an array of namespaced IDs");
        }
        Set<ResourceLocation> result = new LinkedHashSet<>();
        for (JsonElement value : json.getAsJsonArray(key)) {
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException(key + " entries must be strings");
            }
            String id = value.getAsString();
            if (!id.contains(":")) throw new IllegalArgumentException("Use a full namespaced ID: " + id);
            result.add(ResourceLocation.parse(id));
        }
        return Collections.unmodifiableSet(result);
    }

    public Set<ResourceLocation> entities() {
        return entities;
    }

    public Set<ResourceLocation> items() {
        return items;
    }

    public Set<ResourceLocation> blocks() {
        return blocks;
    }

    public Set<ResourceLocation> recipes() {
        return recipes;
    }

    public boolean disablesRecipeInputs() {
        return disableRecipesUsingRemovedItems;
    }

    public boolean removesEntity(EntityType<?> type) {
        return entities.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    public boolean removesBlock(Block block) {
        return blocks.contains(BuiltInRegistries.BLOCK.getKey(block));
    }

    public boolean removesItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        if (items.contains(BuiltInRegistries.ITEM.getKey(item))) return true;
        if (item instanceof BlockItem blockItem && removesBlock(blockItem.getBlock())) return true;
        // Spawn eggs are derived from the entity list, including modded spawn eggs.
        if (item instanceof SpawnEggItem) {
            for (ResourceLocation id : entities) {
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
                if (type != null && SpawnEggItem.byId(type) == item) return true;
            }
        }
        return false;
    }

    public boolean removesRecipe(ResourceLocation id, Recipe<?> recipe, HolderLookup.Provider registries) {
        if (recipes.contains(id) || removesItem(recipe.getResultItem(registries))) return false;
        if (disableRecipesUsingRemovedItems) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                ItemStack[] choices = ingredient.getItems();
                // Keep tag/alternative ingredients if at least one usable option survives.
                if (choices.length > 0) {
                    boolean allRemoved = true;
                    for (ItemStack choice : choices) {
                        if (!removesItem(choice)) {
                            allRemoved = false;
                            break;
                        }
                    }
                    if (allRemoved) return false;
                }
            }
        }
        return true;
    }

    /**
     * Effective item IDs for generated tags, including block items and spawn eggs.
     */
    public Set<ResourceLocation> effectiveItems() {
        Set<ResourceLocation> result = new LinkedHashSet<>(items);
        for (ResourceLocation id : blocks) {
            Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (block != null && block.asItem() != Items.AIR) result.add(BuiltInRegistries.ITEM.getKey(block.asItem()));
        }
        for (ResourceLocation id : entities) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            SpawnEggItem egg = type == null ? null : SpawnEggItem.byId(type);
            if (egg != null) result.add(BuiltInRegistries.ITEM.getKey(egg));
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * Vanilla convention; explicit loot_tables also covers nonstandard/modded IDs.
     */
    public Set<ResourceLocation> effectiveLootTables() {
        Set<ResourceLocation> result = new LinkedHashSet<>(lootTables);
        for (ResourceLocation id : entities)
            result.add(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "entities/" + id.getPath()));
        for (ResourceLocation id : blocks)
            result.add(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "blocks/" + id.getPath()));
        return Collections.unmodifiableSet(result);
    }
}
