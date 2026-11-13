package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import com.haugen.redux.content.biome.BiomeCatalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Biome keys and their vanilla tag-inheritance sources, in declaration order. */
public final class ReduxBiomes {
    private static final Map<String, Definition> BY_NAME = new LinkedHashMap<>();

    public static final ResourceKey<Biome> MARSH = register("marsh");
    public static final ResourceKey<Biome> BAMBOO_WETLANDS = register("bamboo_wetlands");
    public static final ResourceKey<Biome> GOLDEN_WILDS = register("golden_wilds");
    public static final ResourceKey<Biome> CYPRESS_FIELDS = register("cypress_fields");
    public static final ResourceKey<Biome> MARBLE_CLIFFS = register("marble_cliffs");
    public static final ResourceKey<Biome> WOODED_MARBLE_CLIFFS = register("wooded_marble_cliffs");
    public static final ResourceKey<Biome> ALPINE_MASSIF = register("alpine_massif");
    public static final ResourceKey<Biome> ALPINE_MEADOWS = register("alpine_meadows");
    public static final ResourceKey<Biome> TROPICAL_BASIN = register("tropical_basin");
    public static final ResourceKey<Biome> SCORCHED_DUNES = register("scorched_dunes");
    public static final ResourceKey<Biome> GRAPEVINE_FIELDS = register("grapevine_fields");
    public static final ResourceKey<Biome> ANCIENT_FOREST = register("ancient_forest");
    public static final ResourceKey<Biome> CHARRED_FOREST = register("charred_forest");
    public static final ResourceKey<Biome> PETRIFIED_BADLANDS = register("petrified_badlands");
    public static final ResourceKey<Biome> TUNDRA = register("tundra");
    public static final ResourceKey<Biome> LICHEN_WOODLANDS = register("lichen_woodlands");
    public static final ResourceKey<Biome> CALANCHI = register("calanchi");

    private static final List<Definition> DEFINITIONS = List.copyOf(BY_NAME.values());
    private static final List<ResourceKey<Biome>> KEYS = DEFINITIONS.stream().map(Definition::key).toList();

    private ReduxBiomes() {}

    public static List<Definition> definitions() { return DEFINITIONS; }

    public static List<ResourceKey<Biome>> keys() { return KEYS; }

    public static boolean contains(String name) { return BY_NAME.containsKey(name); }

    public static ResourceKey<Biome> byName(String name) {
        Definition definition = BY_NAME.get(name);
        if (definition == null) throw new IllegalArgumentException("Unknown Redux biome: " + name);
        return definition.key();
    }

    private static ResourceKey<Biome> register(String name) {
        ResourceKey<Biome> registryKey = ResourceKey.create(Registries.BIOME, MinecraftRedux.id(name));
        var entry = BiomeCatalog.entries().get(registryKey.location());
        if (entry == null) throw new IllegalStateException("Missing biome catalog entry: " + name);
        var vanillaSource = ResourceKey.create(Registries.BIOME, entry.vanillaSource());
        if (BY_NAME.putIfAbsent(name, new Definition(registryKey, vanillaSource)) != null)
            throw new IllegalStateException("Duplicate Redux biome: " + name);
        return registryKey;
    }

    public record Definition(ResourceKey<Biome> key, ResourceKey<Biome> vanillaSource) {
        public String name() { return key.location().getPath(); }
    }
}
