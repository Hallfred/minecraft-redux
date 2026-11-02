package com.haugen.redux.advancement;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biomes;

import java.util.stream.Stream;

/** Expand at reload time so installed mods and datapacks contribute their biomes too. */
public final class ReduxBiomeAdvancement {
    private ReduxBiomeAdvancement() {}

    public static void expand(JsonObject advancement, Stream<ResourceLocation> biomes) {
        var criteria = new JsonObject();
        var requirements = new JsonArray();
        biomes.filter(id -> !id.equals(Biomes.THE_VOID.location()))
                // Retired entries remain registered for old saves but no longer generate.
                .filter(id -> !ReduxWorldgenRemovalPolicy.INSTANCE.biomes().containsKey(id))
                .sorted().forEach(id -> {
                    var location = new JsonObject();
                    location.addProperty("biomes", id.toString());
                    var player = new JsonObject();
                    player.add("location", location);
                    var conditions = new JsonObject();
                    conditions.add("player", player);
                    var criterion = new JsonObject();
                    criterion.addProperty("trigger", "minecraft:location");
                    criterion.add("conditions", conditions);
                    criteria.add(id.toString(), criterion);
                    var required = new JsonArray();
                    required.add(id.toString());
                    requirements.add(required);
                });
        advancement.add("criteria", criteria);
        advancement.add("requirements", requirements);
    }
}
