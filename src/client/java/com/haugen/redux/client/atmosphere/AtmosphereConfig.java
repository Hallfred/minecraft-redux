package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Development uses Java defaults; packaged clients load saved settings. Read once at startup. */
public final class AtmosphereConfig {
    public static final AtmosphereConfig INSTANCE = load();
    public boolean enabled = true;
    public boolean lighting = true;
    public boolean fog = true;
    public boolean coloredLighting = true;
    public float coloredLightStrength = 0.30F;
    public boolean bloom = true;
    public float bloomStrength = 0.12F;
    public float bloomThreshold = 0.85F;
    public boolean colorGrading = true;
    public float contrast = 1.12F;
    public float vibrance = 0.22F;
    public boolean waterSurfaceFog = true;
    public boolean heatHaze = true;
    public float waterSurfaceStrength = 0.28F;
    public float fogStartFraction = 0.35F;
    public float fogDistance = 128.0F;
    public float nightFogDistance = 112.0F;
    public float rainFogDistance = 96.0F;
    public float underwaterFogDistance = 82.0F;
    public float minimumBrightness = 0.035F;
    public float gammaInfluence = 0.25F;

    private static AtmosphereConfig load() {
        AtmosphereConfig config = new AtmosphereConfig();
        Path path = FabricLoader.getInstance().getConfigDir().resolve("minecraft-redux-atmosphere.properties");
        boolean javaDefaults = FabricLoader.getInstance().isDevelopmentEnvironment()
                && !Boolean.getBoolean("redux.atmosphere.useConfig");
        Properties values = new Properties();
        boolean save = !javaDefaults && !Files.exists(path);
        try {
            if (!javaDefaults && !save) {
                try (Reader reader = Files.newBufferedReader(path)) { values.load(reader); }
            }
        } catch (IOException | IllegalArgumentException exception) {
            MinecraftRedux.LOGGER.warn("Could not read Redux atmosphere settings; using defaults", exception);
            return config;
        }
        if (!javaDefaults) {
            // Upgrade only unchanged values from the first prototype. Keep custom settings.
            if (!values.containsKey("configVersion")) {
                migrateDefault(values, "fogStartFraction", 0.25F, config.fogStartFraction);
                migrateDefault(values, "fogDistance", 128F, config.fogDistance);
                migrateDefault(values, "rainFogDistance", 80F, config.rainFogDistance);
                values.setProperty("configVersion", "2");
                save = true;
            }
            if (values.getProperty("configVersion").equals("2")) {
                migrateDefault(values, "bloomStrength", 0.12F, config.bloomStrength);
                migrateDefault(values, "bloomThreshold", 0.78F, config.bloomThreshold);
                values.setProperty("configVersion", "3");
                save = true;
            }
            Properties defaults = config.defaults();
            for (String key : defaults.stringPropertyNames()) {
                if (!values.containsKey(key)) {
                    values.setProperty(key, defaults.getProperty(key));
                    save = true;
                }
            }
        }
        config.enabled = flag(values, "enabled", config.enabled);
        config.lighting = flag(values, "lighting", config.lighting);
        config.fog = flag(values, "fog", config.fog);
        config.coloredLighting = flag(values, "coloredLighting", config.coloredLighting);
        config.coloredLightStrength = number(values, "coloredLightStrength", config.coloredLightStrength, 0, 1);
        config.bloom = flag(values, "bloom", config.bloom);
        config.bloomStrength = number(values, "bloomStrength", config.bloomStrength, 0, 0.4F);
        config.bloomThreshold = number(values, "bloomThreshold", config.bloomThreshold, 0.5F, 1);
        config.colorGrading = flag(values, "colorGrading", config.colorGrading);
        config.contrast = number(values, "contrast", config.contrast, 0.8F, 1.35F);
        config.vibrance = number(values, "vibrance", config.vibrance, 0, 0.5F);
        config.waterSurfaceFog = flag(values, "waterSurfaceFog", config.waterSurfaceFog);
        config.heatHaze = flag(values, "heatHaze", config.heatHaze);
        config.waterSurfaceStrength = number(values, "waterSurfaceStrength", config.waterSurfaceStrength, 0, 0.5F);
        config.fogStartFraction = number(values, "fogStartFraction", config.fogStartFraction, 0, 0.95F);
        config.fogDistance = number(values, "fogDistance", config.fogDistance, 16, 1024);
        config.nightFogDistance = number(values, "nightFogDistance", config.nightFogDistance, 16, config.fogDistance);
        config.rainFogDistance = number(values, "rainFogDistance", config.rainFogDistance, 16, config.fogDistance);
        config.underwaterFogDistance = number(values, "underwaterFogDistance", config.underwaterFogDistance, 1, 1024);
        config.minimumBrightness = number(values, "minimumBrightness", config.minimumBrightness, 0, 0.2F);
        config.gammaInfluence = number(values, "gammaInfluence", config.gammaInfluence, 0, 1);
        if (save) {
            try {
                Files.createDirectories(path.getParent());
                try (Writer writer = Files.newBufferedWriter(path)) {
                    values.store(writer, "Redux atmosphere: restart the client after editing. Distances are in blocks.");
                }
            } catch (IOException exception) {
                MinecraftRedux.LOGGER.warn("Could not save Redux atmosphere settings", exception);
            }
        }
        MinecraftRedux.LOGGER.info(
                "Redux atmosphere [{}]: enabled={}, lighting={}, coloredLighting={} (strength={}), "
                        + "bloom={} (strength={}, threshold={}), colorGrading={} (contrast={}, vibrance={}), "
                        + "fog={} (start={}, day={}, night={}, rain={}), waterSurfaceFog={} (strength={})",
                javaDefaults ? "Java defaults (development)" : path.toAbsolutePath(),
                config.enabled, config.lighting, config.coloredLighting, config.coloredLightStrength,
                config.bloom, config.bloomStrength, config.bloomThreshold, config.colorGrading, config.contrast, config.vibrance,
                config.fog, config.fogStartFraction, config.fogDistance, config.nightFogDistance, config.rainFogDistance,
                config.waterSurfaceFog, config.waterSurfaceStrength);
        return config;
    }

    private Properties defaults() {
        Properties values = new Properties();
        values.setProperty("enabled", Boolean.toString(enabled));
        values.setProperty("lighting", Boolean.toString(lighting));
        values.setProperty("fog", Boolean.toString(fog));
        values.setProperty("coloredLighting", Boolean.toString(coloredLighting));
        values.setProperty("coloredLightStrength", Float.toString(coloredLightStrength));
        values.setProperty("bloom", Boolean.toString(bloom));
        values.setProperty("bloomStrength", Float.toString(bloomStrength));
        values.setProperty("bloomThreshold", Float.toString(bloomThreshold));
        values.setProperty("colorGrading", Boolean.toString(colorGrading));
        values.setProperty("contrast", Float.toString(contrast));
        values.setProperty("vibrance", Float.toString(vibrance));
        values.setProperty("waterSurfaceFog", Boolean.toString(waterSurfaceFog));
        values.setProperty("heatHaze", Boolean.toString(heatHaze));
        values.setProperty("waterSurfaceStrength", Float.toString(waterSurfaceStrength));
        values.setProperty("fogStartFraction", Float.toString(fogStartFraction));
        values.setProperty("fogDistance", Float.toString(fogDistance));
        values.setProperty("nightFogDistance", Float.toString(nightFogDistance));
        values.setProperty("rainFogDistance", Float.toString(rainFogDistance));
        values.setProperty("underwaterFogDistance", Float.toString(underwaterFogDistance));
        values.setProperty("minimumBrightness", Float.toString(minimumBrightness));
        values.setProperty("gammaInfluence", Float.toString(gammaInfluence));
        return values;
    }

    private static void migrateDefault(Properties values, String key, float previous, float replacement) {
        String current = values.getProperty(key);
        if (current == null) return;
        try {
            if (Float.parseFloat(current) == previous) values.setProperty(key, Float.toString(replacement));
        } catch (NumberFormatException ignored) {
            // The normal numeric reader below reports invalid values and uses a fallback.
        }
    }

    private static boolean flag(Properties values, String key, boolean fallback) {
        String value = values.getProperty(key, Boolean.toString(fallback)).trim();
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        MinecraftRedux.LOGGER.warn("Invalid atmosphere setting {}: using {}", key, fallback);
        return fallback;
    }

    private static float number(Properties values, String key, float fallback, float min, float max) {
        float value = fallback;
        try {
            value = Float.parseFloat(values.getProperty(key, Float.toString(fallback)));
            if (!Float.isFinite(value)) throw new NumberFormatException("Non-finite value");
        } catch (NumberFormatException exception) {
            MinecraftRedux.LOGGER.warn("Invalid atmosphere setting {}: using {}", key, fallback);
            value = fallback;
        }
        // Fallbacks must also respect dependent limits, e.g. a shorter custom fogDistance.
        return Math.max(min, Math.min(max, value));
    }
}
