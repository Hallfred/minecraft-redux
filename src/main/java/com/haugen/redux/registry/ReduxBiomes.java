package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Biome keys and their vanilla tag-inheritance sources, in declaration order. */
public final class ReduxBiomes {
    private static final Map<String, Definition> BY_NAME = new LinkedHashMap<>();

    public static final ResourceKey<Biome> MARSH = register("marsh", Biomes.SWAMP);
    public static final ResourceKey<Biome> BAMBOO_WETLANDS = register("bamboo_wetlands", Biomes.MANGROVE_SWAMP);
    public static final ResourceKey<Biome> GOLDEN_WILDS = register("golden_wilds", Biomes.SAVANNA);
    public static final ResourceKey<Biome> CYPRESS_FIELDS = register("cypress_fields", Biomes.FOREST);
    public static final ResourceKey<Biome> MARBLE_CLIFFS = register("marble_cliffs", Biomes.STONY_SHORE);
    public static final ResourceKey<Biome> WOODED_MARBLE_CLIFFS = register("wooded_marble_cliffs", Biomes.STONY_SHORE);
    public static final ResourceKey<Biome> ALPINE_MASSIF = register("alpine_massif", Biomes.JAGGED_PEAKS);
    public static final ResourceKey<Biome> ALPINE_MEADOWS = register("alpine_meadows", Biomes.MEADOW);
    public static final ResourceKey<Biome> TROPICAL_BASIN = register("tropical_basin", Biomes.JUNGLE);
    public static final ResourceKey<Biome> SCORCHED_DUNES = register("scorched_dunes", Biomes.DESERT);
    public static final ResourceKey<Biome> GRAPEVINE_FIELDS = register("grapevine_fields", Biomes.SAVANNA);
    public static final ResourceKey<Biome> ANCIENT_FOREST = register("ancient_forest", Biomes.OLD_GROWTH_SPRUCE_TAIGA);
    public static final ResourceKey<Biome> CHARRED_FOREST = register("charred_forest", Biomes.TAIGA);
    public static final ResourceKey<Biome> PETRIFIED_BADLANDS = register("petrified_badlands", Biomes.BADLANDS);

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

    private static ResourceKey<Biome> register(String name, ResourceKey<Biome> vanillaSource) {
        ResourceKey<Biome> registryKey = ResourceKey.create(Registries.BIOME, MinecraftRedux.id(name));
        if (BY_NAME.putIfAbsent(name, new Definition(registryKey, vanillaSource)) != null)
            throw new IllegalStateException("Duplicate Redux biome: " + name);
        return registryKey;
    }

    public record Definition(ResourceKey<Biome> key, ResourceKey<Biome> vanillaSource) {
        public String name() { return key.location().getPath(); }
    }
}
