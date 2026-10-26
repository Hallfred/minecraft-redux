package com.haugen.redux.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Writes normal 1.21.1 data paths; it never deletes source files or registry entries.
 */
public final class ReduxContentPurgeProvider implements DataProvider {
    private final PackOutput output;

    public ReduxContentPurgeProvider(FabricDataOutput output) {
        this.output = output;
    }

    private static JsonObject originalRecipeOrPlaceholder(ResourceLocation id) {
        String path = "/data/" + id.getNamespace() + "/recipe/" + id.getPath() + ".json";
        try (InputStream stream = ReduxContentPurgeProvider.class.getResourceAsStream(path)) {
            if (stream != null) {
                return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot read recipe " + id, exception);
        }
        // A valid inert carrier for a datapack-only recipe not on the classpath.
        // The false Fabric condition prevents this serializer from ever loading.
        JsonObject placeholder = new JsonObject();
        placeholder.addProperty("type", "minecraft:crafting_special_repairitem");
        placeholder.addProperty("category", "misc");
        return placeholder;
    }

    private static JsonObject noOpFeature() {
        JsonObject result = new JsonObject();
        result.addProperty("type", "minecraft:no_op");
        result.add("config", new JsonObject());
        return result;
    }

    private static JsonObject readRequiredJson(ResourceLocation id, String directory) {
        String path = "/data/" + id.getNamespace() + "/" + directory + "/" + id.getPath() + ".json";
        try (InputStream stream = ReduxContentPurgeProvider.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Cannot find " + path + " on the DataGen classpath");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot override removed worldgen resource " + id, exception);
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        ReduxContentRemovalPolicy policy = ReduxContentRemovalPolicy.INSTANCE;
        var writes = new ArrayList<CompletableFuture<?>>();
        for (ResourceLocation id : policy.recipes()) {
            JsonObject recipe = originalRecipeOrPlaceholder(id);
            JsonObject alwaysTrue = new JsonObject();
            alwaysTrue.addProperty("condition", "fabric:true");
            JsonObject alwaysFalse = new JsonObject();
            alwaysFalse.addProperty("condition", "fabric:not");
            alwaysFalse.add("value", alwaysTrue);
            JsonArray conditions = new JsonArray();
            conditions.add(alwaysFalse);
            recipe.add("fabric:load_conditions", conditions);
            writes.add(DataProvider.saveStable(cache, recipe, dataPath(id, "recipe")));
        }
        for (ResourceLocation id : policy.effectiveLootTables()) {
            JsonObject table = new JsonObject();
            table.addProperty("type", "minecraft:empty");
            table.add("pools", new JsonArray());
            writes.add(DataProvider.saveStable(cache, table, dataPath(id, "loot_table")));
        }
        writes.add(writeTag(cache, "entity_type", policy.entities()));
        writes.add(writeTag(cache, "item", policy.effectiveItems()));
        writes.add(writeTag(cache, "block", policy.blocks()));
        ReduxWorldgenRemovalPolicy worldgen = ReduxWorldgenRemovalPolicy.INSTANCE;
        for (ResourceLocation id : worldgen.structures()) {
            JsonObject structure = readRequiredJson(id, "worldgen/structure");
            structure.add("biomes", new JsonArray());
            writes.add(DataProvider.saveStable(cache, structure, dataPath(id, "worldgen/structure")));
        }
        for (ResourceLocation id : worldgen.configuredFeatures()) {
            writes.add(DataProvider.saveStable(cache, noOpFeature(), dataPath(id, "worldgen/configured_feature")));
        }
        for (ResourceLocation id : worldgen.placedFeatures()) {
            JsonObject placed = new JsonObject();
            placed.add("feature", noOpFeature());
            placed.add("placement", new JsonArray());
            writes.add(DataProvider.saveStable(cache, placed, dataPath(id, "worldgen/placed_feature")));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> writeTag(CachedOutput cache, String type, Set<ResourceLocation> ids) {
        JsonObject tag = new JsonObject();
        tag.addProperty("replace", false);
        JsonArray values = new JsonArray();
        ids.stream().sorted().forEach(id -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", id.toString());
            entry.addProperty("required", false);
            values.add(entry);
        });
        tag.add("values", values);
        return DataProvider.saveStable(cache, tag, dataPath(
                MinecraftRedux.id("removed"), "tags/" + type));
    }

    private Path dataPath(ResourceLocation id, String directory) {
        return output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(id.getNamespace())
                .resolve(directory).resolve(id.getPath() + ".json");
    }

    @Override
    public String getName() {
        return "Redux content removal";
    }
}
