package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Development uses Java defaults; packaged clients load saved settings. Reloaded with client resources. */
public final class AtmosphereConfig {
    public static AtmosphereConfig INSTANCE = new AtmosphereConfig();

    static void reload() {
        INSTANCE = load();
    }
    public boolean enabled = true;
    public boolean lighting = true;
    public boolean fog = true;
    public boolean coloredLighting = true;
    public float coloredLightStrength = 0.30F;
    public boolean waterSurfaceFog = true;
    public float waterSurfaceStrength = 0.28F;
    public float fogStartFraction = 0.35F;
    public float fogDistance = 160.0F;
    public float nightFogDistance = 140.0F;
    public float rainFogDistance = 120.0F;
    public float underwaterFogDistance = 82.0F;
    public float minimumBrightness = 0.035F;
    public float gammaInfluence = 0.25F;

    public boolean referenceMode = false;
    public boolean toneMapping = true;
    public boolean colorGrading = true;
    public boolean splitToning = true;
    public boolean filmGrain = true;
    public boolean atmosphericPerspective = true;
    public float highlightCompression = 0.12F;
    public float saturation = 0.92F;
    public float gradeContrast = 0.95F;
    public float blackLift = 0.008F;
    public float splitToneStrength = 0.035F;
    public float grainStrength = 0.025F;
    public float grainSize = 1.3F;
    public float grainRefreshHz = 16F;
    public float hazeStart = 28F;
    public float airDensity = 0.00225F;
    public float groundFogScale = 30F;
    public float rainDensityMultiplier = 2F;
    public float distantDesaturation = 0.20F;

    public boolean stylizedLighting = true;
    public float sunlightStrength = 0.16F;
    public float sunShadowStrength = 0.34F;
    public float firelightBloom = 0.075F;

    public boolean painterlySky = true;
    public boolean painterlyClouds = true;
    public boolean stylizedWater = true;
    public boolean biomeAtmosphere = true;

    boolean imageTreatment() {
        return toneMapping || colorGrading || splitToning || filmGrain;
    }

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
                migrateDefault(values, "rainFogDistance", 80F, 96F);
                values.setProperty("configVersion", "2");
                save = true;
            }
            if (!values.containsKey("phase4FogDefaults")) {
                migrateDefault(values, "fogDistance", 128F, 136F);
                migrateDefault(values, "nightFogDistance", 112F, 120F);
                migrateDefault(values, "rainFogDistance", 96F, 104F);
                migrateDefault(values, "airDensity", 0.0025F, config.airDensity);
                values.setProperty("phase4FogDefaults", "true");
                save = true;
            }
            if (!values.containsKey("openViewFogDefaults")) {
                migrateDefault(values, "fogDistance", 136F, config.fogDistance);
                migrateDefault(values, "nightFogDistance", 120F, config.nightFogDistance);
                migrateDefault(values, "rainFogDistance", 104F, config.rainFogDistance);
                values.setProperty("openViewFogDefaults", "true");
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
        config.waterSurfaceFog = flag(values, "waterSurfaceFog", config.waterSurfaceFog);
        config.waterSurfaceStrength = number(values, "waterSurfaceStrength", config.waterSurfaceStrength, 0, 0.5F);
        config.fogStartFraction = number(values, "fogStartFraction", config.fogStartFraction, 0, 0.95F);
        config.fogDistance = number(values, "fogDistance", config.fogDistance, 16, 1024);
        config.nightFogDistance = number(values, "nightFogDistance", config.nightFogDistance, 16, config.fogDistance);
        config.rainFogDistance = number(values, "rainFogDistance", config.rainFogDistance, 16, config.fogDistance);
        config.underwaterFogDistance = number(values, "underwaterFogDistance", config.underwaterFogDistance, 1, 1024);
        config.minimumBrightness = number(values, "minimumBrightness", config.minimumBrightness, 0, 0.2F);
        config.gammaInfluence = number(values, "gammaInfluence", config.gammaInfluence, 0, 1);
        config.referenceMode = flag(values, "referenceMode", config.referenceMode);
        config.toneMapping = flag(values, "toneMapping", config.toneMapping);
        config.colorGrading = flag(values, "painterlyGrading", config.colorGrading);
        config.splitToning = flag(values, "splitToning", config.splitToning);
        config.filmGrain = flag(values, "filmGrain", config.filmGrain);
        config.atmosphericPerspective = flag(values, "atmosphericPerspective", config.atmosphericPerspective);
        config.highlightCompression = number(values, "highlightCompression", config.highlightCompression, 0, 0.5F);
        config.saturation = number(values, "saturation", config.saturation, 0, 1.25F);
        config.gradeContrast = number(values, "gradeContrast", config.gradeContrast, 0.75F, 1.25F);
        config.blackLift = number(values, "blackLift", config.blackLift, 0, 0.03F);
        config.splitToneStrength = number(values, "splitToneStrength", config.splitToneStrength, 0, 0.10F);
        config.grainStrength = number(values, "grainStrength", config.grainStrength, 0, 0.08F);
        config.grainSize = number(values, "grainSize", config.grainSize, 1, 4);
        config.grainRefreshHz = number(values, "grainRefreshHz", config.grainRefreshHz, 0, 30);
        config.hazeStart = number(values, "hazeStart", config.hazeStart, 0, 96);
        config.airDensity = number(values, "airDensity", config.airDensity, 0, 0.02F);
        config.groundFogScale = number(values, "groundFogScale", config.groundFogScale, 8, 96);
        config.rainDensityMultiplier = number(values, "rainDensityMultiplier", config.rainDensityMultiplier, 1, 4);
        config.distantDesaturation = number(values, "distantDesaturation", config.distantDesaturation, 0, 0.5F);
        config.stylizedLighting = flag(values, "stylizedLighting", config.stylizedLighting);
        config.sunlightStrength = number(values, "sunlightStrength", config.sunlightStrength, 0, 0.4F);
        config.sunShadowStrength = number(values, "sunShadowStrength", config.sunShadowStrength, 0, 0.65F);
        config.firelightBloom = number(values, "firelightBloom", config.firelightBloom, 0, 0.2F);
        config.painterlySky = flag(values, "painterlySky", config.painterlySky);
        config.painterlyClouds = flag(values, "painterlyClouds", config.painterlyClouds);
        config.stylizedWater = flag(values, "stylizedWater", config.stylizedWater);
        config.biomeAtmosphere = flag(values, "biomeAtmosphere", config.biomeAtmosphere);
        if (save) {
            try {
                Files.createDirectories(path.getParent());
                try (Writer writer = Files.newBufferedWriter(path)) {
                    values.store(writer, "Redux atmosphere: reload resources after editing. Distances are in blocks.");
                }
            } catch (IOException exception) {
                MinecraftRedux.LOGGER.warn("Could not save Redux atmosphere settings", exception);
            }
        }
        MinecraftRedux.LOGGER.info("Atmosphere settings from {} (referenceMode={}, atmosphericPerspective={})",
                javaDefaults ? "Java defaults (development)" : path.toAbsolutePath(),
                config.referenceMode, config.atmosphericPerspective);
        return config;
    }

    private Properties defaults() {
        Properties values = new Properties();
        values.setProperty("enabled", Boolean.toString(enabled));
        values.setProperty("lighting", Boolean.toString(lighting));
        values.setProperty("fog", Boolean.toString(fog));
        values.setProperty("coloredLighting", Boolean.toString(coloredLighting));
        values.setProperty("coloredLightStrength", Float.toString(coloredLightStrength));
        values.setProperty("waterSurfaceFog", Boolean.toString(waterSurfaceFog));
        values.setProperty("waterSurfaceStrength", Float.toString(waterSurfaceStrength));
        values.setProperty("fogStartFraction", Float.toString(fogStartFraction));
        values.setProperty("fogDistance", Float.toString(fogDistance));
        values.setProperty("nightFogDistance", Float.toString(nightFogDistance));
        values.setProperty("rainFogDistance", Float.toString(rainFogDistance));
        values.setProperty("underwaterFogDistance", Float.toString(underwaterFogDistance));
        values.setProperty("minimumBrightness", Float.toString(minimumBrightness));
        values.setProperty("gammaInfluence", Float.toString(gammaInfluence));
        values.setProperty("referenceMode", Boolean.toString(referenceMode));
        values.setProperty("toneMapping", Boolean.toString(toneMapping));
        values.setProperty("painterlyGrading", Boolean.toString(colorGrading));
        values.setProperty("splitToning", Boolean.toString(splitToning));
        values.setProperty("filmGrain", Boolean.toString(filmGrain));
        values.setProperty("atmosphericPerspective", Boolean.toString(atmosphericPerspective));
        values.setProperty("highlightCompression", Float.toString(highlightCompression));
        values.setProperty("saturation", Float.toString(saturation));
        values.setProperty("gradeContrast", Float.toString(gradeContrast));
        values.setProperty("blackLift", Float.toString(blackLift));
        values.setProperty("splitToneStrength", Float.toString(splitToneStrength));
        values.setProperty("grainStrength", Float.toString(grainStrength));
        values.setProperty("grainSize", Float.toString(grainSize));
        values.setProperty("grainRefreshHz", Float.toString(grainRefreshHz));
        values.setProperty("hazeStart", Float.toString(hazeStart));
        values.setProperty("airDensity", Float.toString(airDensity));
        values.setProperty("groundFogScale", Float.toString(groundFogScale));
        values.setProperty("rainDensityMultiplier", Float.toString(rainDensityMultiplier));
        values.setProperty("distantDesaturation", Float.toString(distantDesaturation));
        values.setProperty("stylizedLighting", Boolean.toString(stylizedLighting));
        values.setProperty("sunlightStrength", Float.toString(sunlightStrength));
        values.setProperty("sunShadowStrength", Float.toString(sunShadowStrength));
        values.setProperty("firelightBloom", Float.toString(firelightBloom));
        values.setProperty("painterlySky", Boolean.toString(painterlySky));
        values.setProperty("painterlyClouds", Boolean.toString(painterlyClouds));
        values.setProperty("stylizedWater", Boolean.toString(stylizedWater));
        values.setProperty("biomeAtmosphere", Boolean.toString(biomeAtmosphere));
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
