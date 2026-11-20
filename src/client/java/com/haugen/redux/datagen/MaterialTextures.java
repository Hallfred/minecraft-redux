package com.haugen.redux.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;

/** Model names stay stable while uploaded textures live in their material folders. */
final class MaterialTextures {
    private static final Map<String, String> PATHS = new HashMap<>();
    static {
        com.haugen.redux.content.wood.WoodContent.sets().forEach(set -> PATHS.putAll(set.assets().textures()));
        for (String part : new String[]{"marble", "marble_bricks", "marble_pillar", "marble_pillar_top"})
            path(part, "marble/" + part);
        path("marble_capstone", "marble/capstone_marble");
        path("marble_capstone_top", "marble/capstone_marble_top");
        path("limestone", "limestone/limestone");
        path("limestone_bricks", "limestone/brick_limestone");
        path("cobbled_limestone", "limestone/cobbled_limestone");
        path("carved_limestone", "limestone/carved_limestone");
        path("cinnabar", "red_rock");
        PATHS.put("minecraft-redux:block/cinnabar_bricks", "minecraft:block/red_nether_bricks");
        PATHS.put("minecraft-redux:block/chiseled_cinnabar", "minecraft:block/chiseled_nether_bricks");
        PATHS.put("minecraft-redux:block/sulfur", "minecraft:block/yellow_terracotta");
        PATHS.put("minecraft-redux:block/sulfur_bricks", "minecraft:block/mud_bricks");
        PATHS.put("minecraft-redux:block/chiseled_sulfur", "minecraft:block/chiseled_sandstone");
    }

    private static void path(String name, String asset) {
        PATHS.put("minecraft-redux:block/" + name, "minecraft-redux:block/" + asset);
    }

    static JsonObject relocate(JsonObject model) {
        if (model.has("textures")) model.getAsJsonObject("textures").entrySet().forEach(entry -> {
            String value = entry.getValue().getAsString();
            if (PATHS.containsKey(value)) entry.setValue(new com.google.gson.JsonPrimitive(PATHS.get(value)));
        });
        return model;
    }

    static JsonElement model(JsonElement model) {
        return relocate(model.getAsJsonObject().deepCopy());
    }
}
