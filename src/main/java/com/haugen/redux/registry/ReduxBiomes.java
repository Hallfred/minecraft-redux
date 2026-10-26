package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

import java.util.HashMap;

public class ReduxBiomes {

    public static HashMap<String, ResourceKey<Biome>> BiomesHashMap = new HashMap<>();
    public static final ResourceKey<Biome> MARSH = register("marsh");
    public static final ResourceKey<Biome> BAMBOO_WETLANDS = register("bamboo_wetlands");
    public static final ResourceKey<Biome> GOLDEN_WILDS = register("golden_wilds");
    public static final ResourceKey<Biome> CYPRESS_FIELDS = register("cypress_fields");
    public static final ResourceKey<Biome> BLOOMING_DUNES = register("blooming_dunes");
    public static final ResourceKey<Biome> MARBLE_CLIFFS = register("marble_cliffs");
    public static final ResourceKey<Biome> ALPINE_MASSIF = register("alpine_massif");
    public static final ResourceKey<Biome> ALPINE_MEADOWS = register("alpine_meadows");
    public static final ResourceKey<Biome> TROPICAL_BASIN = register("tropical_basin");
    public static final ResourceKey<Biome> SCORCHED_DUNES = register("scorched_dunes");
    public static final ResourceKey<Biome> GRAPEVINE_FIELDS = register("grapevine_fields");
    public static final ResourceKey<Biome> ANCIENT_FOREST = register("ancient_forest");
    public static final ResourceKey<Biome> CHARRED_FOREST = register("charred_forest");
    public static final ResourceKey<Biome> PETRIFIED_BADLANDS = register("petrified_badlands");

    // Source compatibility for older features; these aliases do not add biome variants.
    @Deprecated public static final ResourceKey<Biome> WHITE_CLIFFS = MARBLE_CLIFFS;
    @Deprecated public static final ResourceKey<Biome> ALPINE_CLEARINGS = ALPINE_MEADOWS;
    @Deprecated public static final ResourceKey<Biome> ALPINE_HIGHLANDS = ALPINE_MASSIF;
    @Deprecated public static final ResourceKey<Biome> GRAPEVINE_SHRUBLANDS = GRAPEVINE_FIELDS;

    private static ResourceKey<Biome> register(String name) {
        ResourceKey<Biome> registryKey = ResourceKey.create(Registries.BIOME, MinecraftRedux.id(name));
        BiomesHashMap.put(name, registryKey);
        return registryKey;
    }
}
