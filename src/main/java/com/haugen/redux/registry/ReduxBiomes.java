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
    public static final ResourceKey<Biome> WHITE_CLIFFS = register("white_cliffs");
    public static final ResourceKey<Biome> PRAIRIE = register("prairie");
    public static final ResourceKey<Biome> ALPINE_CLEARINGS = register("alpine_clearings");
    public static final ResourceKey<Biome> ALPINE_HIGHLANDS = register("alpine_highlands");
    public static final ResourceKey<Biome> TROPICAL_SHORES = register("tropical_shores");
    public static final ResourceKey<Biome> TROPICAL_WOODS = register("tropical_woods");
    public static final ResourceKey<Biome> TROPICAL_BASIN = register("tropical_basin");
    public static final ResourceKey<Biome> SCORCHED_DUNES = register("scorched_dunes");
    public static final ResourceKey<Biome> GRAPEVINE_FIELDS = register("grapevine_fields");
    public static final ResourceKey<Biome> GRAPEVINE_SHRUBLANDS = register("grapevine_shrublands");

    private static ResourceKey<Biome> register(String name) {
        ResourceKey<Biome> registryKey = ResourceKey.create(Registries.BIOME, MinecraftRedux.id(name));
        BiomesHashMap.put(name, registryKey);
        return registryKey;
    }
}
