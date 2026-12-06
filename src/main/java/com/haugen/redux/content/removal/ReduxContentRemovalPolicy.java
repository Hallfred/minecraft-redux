package com.haugen.redux.content.removal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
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
import java.util.HashSet;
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
    private volatile ResolvedContent resolvedContent;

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
        return resolved().entities().contains(type);
    }

    public boolean removesBlock(Block block) {
        return resolved().blocks().contains(block);
    }

    public boolean removesItem(ItemStack stack) {
        return !stack.isEmpty() && resolved().items().contains(stack.getItem());
    }

    public boolean retainsRecipe(ResourceLocation id, Recipe<?> recipe, HolderLookup.Provider registries) {
        if (recipes.contains(id) || removesItem(recipe.getResultItem(registries))) return false;
        if (disableRecipesUsingRemovedItems) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient == Ingredient.EMPTY) continue;
                ItemStack[] choices = ingredient.getItems();
                // Keep tag/alternative ingredients only if a usable option survives.
                if (choices.length == 0) return false;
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
        return true;
    }

    /**
     * Effective item IDs for generated tags, including block items and spawn eggs.
     */
    public Set<ResourceLocation> effectiveItems() {
        return resolved().itemIds();
    }

    /**
     * First used by datagen, biome modification or creative-tab callbacks, after
     * mod initializers have finished registering blocks, items and spawn eggs.
     * The built-in registries do not change during datapack reloads.
     */
    private ResolvedContent resolved() {
        var result = resolvedContent;
        if (result == null) {
            synchronized (this) {
                result = resolvedContent;
                if (result == null) {
                    var entityTypes = resolve(entities, BuiltInRegistries.ENTITY_TYPE);
                    var blockTypes = resolve(blocks, BuiltInRegistries.BLOCK);
                    var itemTypes = resolve(items, BuiltInRegistries.ITEM);
                    for (Item item : BuiltInRegistries.ITEM) {
                        if (item instanceof BlockItem blockItem && blockTypes.contains(blockItem.getBlock())) {
                            itemTypes.add(item);
                        }
                    }
                    for (EntityType<?> type : entityTypes) {
                        SpawnEggItem egg = SpawnEggItem.byId(type);
                        if (egg != null) itemTypes.add(egg);
                    }
                    var itemIds = new LinkedHashSet<>(items);
                    itemTypes.forEach(item -> itemIds.add(BuiltInRegistries.ITEM.getKey(item)));
                    result = new ResolvedContent(Set.copyOf(entityTypes), Set.copyOf(blockTypes),
                            Set.copyOf(itemTypes), Collections.unmodifiableSet(itemIds));
                    resolvedContent = result;
                }
            }
        }
        return result;
    }

    private static <T> Set<T> resolve(Set<ResourceLocation> ids, Registry<T> registry) {
        Set<T> result = new HashSet<>();
        ids.forEach(id -> registry.getOptional(id).ifPresent(result::add));
        return result;
    }

    private record ResolvedContent(Set<EntityType<?>> entities, Set<Block> blocks,
                                   Set<Item> items, Set<ResourceLocation> itemIds) {}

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
