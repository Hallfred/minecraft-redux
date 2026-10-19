package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Client-only settings, read once at startup. */
public final class AtmosphereConfig {
    public static final AtmosphereConfig INSTANCE = load();
    public boolean enabled = true;
    public boolean lighting = true;
    public boolean fog = true;
    public float fogStartFraction = 0.35F;
    public float fogDistance = 144.0F;
    public float rainFogDistance = 96.0F;
    public float minimumBrightness = 0.04F;
    public float gammaInfluence = 0.25F;

    private static AtmosphereConfig load() {
        AtmosphereConfig config = new AtmosphereConfig();
        Path path = FabricLoader.getInstance().getConfigDir().resolve("minecraft-redux-atmosphere.properties");
        Properties values = new Properties();
        try {
            boolean save = !Files.exists(path);
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path)) { values.load(reader); }
            } else {
                Files.createDirectories(path.getParent());
                values.setProperty("enabled", "true");
                values.setProperty("lighting", "true");
                values.setProperty("fog", "true");
                values.setProperty("fogStartFraction", "0.35");
                values.setProperty("fogDistance", "144");
                values.setProperty("rainFogDistance", "96");
                values.setProperty("minimumBrightness", "0.035");
                values.setProperty("gammaInfluence", "0.25");
            }
            // Upgrade only unchanged values from the first prototype. Keep custom settings.
            if (!values.containsKey("configVersion")) {
                migrateDefault(values, "fogStartFraction", 0.25F, "0.35");
                migrateDefault(values, "fogDistance", 128F, "144");
                migrateDefault(values, "rainFogDistance", 80F, "96");
                values.setProperty("configVersion", "2");
                save = true;
            }
            config.enabled = Boolean.parseBoolean(values.getProperty("enabled", "true"));
            config.lighting = Boolean.parseBoolean(values.getProperty("lighting", "true"));
            config.fog = Boolean.parseBoolean(values.getProperty("fog", "true"));
            config.fogStartFraction = number(values, "fogStartFraction", 0.35F, 0, 0.95F);
            config.fogDistance = number(values, "fogDistance", 144, 16, 1024);
            config.rainFogDistance = number(values, "rainFogDistance", 96, 16, config.fogDistance);
            config.minimumBrightness = number(values, "minimumBrightness", 0.035F, 0, 0.2F);
            config.gammaInfluence = number(values, "gammaInfluence", 0.25F, 0, 1);
            if (save) {
                try (Writer writer = Files.newBufferedWriter(path)) {
                    values.store(writer, "Redux atmosphere: restart the client after editing. Distances are in blocks.");
                }
            }
        } catch (IOException | IllegalArgumentException exception) {
            MinecraftRedux.LOGGER.warn("Could not read Redux atmosphere settings; using defaults where needed", exception);
        }
        return config;
    }

    private static void migrateDefault(Properties values, String key, float previous, String replacement) {
        String current = values.getProperty(key);
        if (current == null) return;
        try {
            if (Float.parseFloat(current) == previous) values.setProperty(key, replacement);
        } catch (NumberFormatException ignored) {
            // The normal numeric reader below reports invalid values and uses a fallback.
        }
    }

    private static float number(Properties values, String key, float fallback, float min, float max) {
        try {
            float value = Float.parseFloat(values.getProperty(key, Float.toString(fallback)));
            return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
        } catch (NumberFormatException exception) {
            MinecraftRedux.LOGGER.warn("Invalid atmosphere setting {}: using {}", key, fallback);
            return fallback;
        }
    }
}
