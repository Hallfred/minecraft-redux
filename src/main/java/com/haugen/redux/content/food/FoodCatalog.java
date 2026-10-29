package com.haugen.redux.content.food;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Pinned, normalized Matcha source data; shared by registration and datagen. */
public final class FoodCatalog {
    public static final JsonObject DATA = load();

    private static JsonObject load() {
        try (var stream = FoodCatalog.class.getResourceAsStream("/redux/matcha/food-and-fishing.json")) {
            if (stream == null) throw new IllegalStateException("Missing food and fishing catalog");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    private FoodCatalog() {}
}
