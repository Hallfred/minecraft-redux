package com.haugen.redux.datagen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/** Model names stay stable while uploaded textures live in their material folders. */
final class MaterialTextures {
    private static final Map<String, String> PATHS = new HashMap<>();
    static {
        for (String wood : new String[]{"palm", "cypress"}) {
            for (String part : new String[]{"log", "log_top", "planks", "leaves", "sapling", "door_bottom", "door_top", "trapdoor"}) {
                String file = wood.equals("cypress") && part.equals("trapdoor") ? "trapdoor" : wood + "_" + part;
                path(wood + "_" + part, wood + "/" + file);
            }
        }
        for (String part : new String[]{"marble", "marble_bricks", "marble_pillar", "marble_pillar_top"})
            path(part, "marble/" + part);
        path("marble_capstone", "marble/capstone_marble");
        path("marble_capstone_top", "marble/capstone_marble_top");
        path("limestone", "limestone/limestone");
        path("limestone_bricks", "limestone/brick_limestone");
        path("cobbled_limestone", "limestone/cobbled_limestone");
        path("carved_limestone", "limestone/carved_limestone");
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
