package com.haugen.redux.datagen;

import com.google.gson.JsonParser;
import java.nio.file.Path;

/** Validate ownership at the contribution boundary before any generated output is written. */
final class ReduxResourceValidation {
    static void verify() {
        var contributions = new ResourceContributions();
        var model = Path.of("assets/test/models/item/example.json");
        var value = JsonParser.parseString("{\"parent\":\"minecraft:item/generated\"}").getAsJsonObject();
        contributions.add("first", model, value);
        try {
            contributions.add("second", model, value);
            throw new IllegalStateException("Exclusive resources must reject duplicate owners even when bytes agree");
        } catch (IllegalStateException expected) {
            if (!expected.getMessage().contains("first and second")) throw expected;
        }
        var tag = Path.of("data/test/tags/item/example.json");
        contributions.add("generated", tag, JsonParser.parseString(
                "{\"replace\":false,\"values\":[\"test:first\"]}").getAsJsonObject());
        contributions.add("authored", tag, JsonParser.parseString(
                "{\"replace\":true,\"values\":[\"test:first\",\"test:second\"]}").getAsJsonObject());
        var merged = contributions.files().get(tag);
        if (merged.getAsJsonArray("values").size() != 2 || !merged.get("replace").getAsBoolean())
            throw new IllegalStateException("Tag contributions must preserve replacement and unique members");
        var language = Path.of("assets/test/lang/en_us.json");
        contributions.add("names", language, JsonParser.parseString("{\"key\":\"Name\"}").getAsJsonObject());
        try {
            contributions.add("conflict", language, JsonParser.parseString("{\"key\":\"Other\"}").getAsJsonObject());
            throw new IllegalStateException("Translation conflicts must identify their owners");
        } catch (IllegalStateException expected) {
            if (!expected.getMessage().contains("names and conflict")) throw expected;
        }
        value.addProperty("parent", "changed");
        if (!contributions.files().get(model).get("parent").getAsString().equals("minecraft:item/generated"))
            throw new IllegalStateException("Contribution owners must not mutate collected resources after submission");
    }

    private ReduxResourceValidation() {}
}
