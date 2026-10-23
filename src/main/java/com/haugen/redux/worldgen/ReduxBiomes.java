package com.haugen.redux.worldgen;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** Compatibility aliases; new biome keys belong in registry.ReduxBiomes. */
@Deprecated
public final class ReduxBiomes {
    public static final ResourceKey<Biome> GRAPEVINE_FIELDS = com.haugen.redux.registry.ReduxBiomes.GRAPEVINE_FIELDS;
    public static final ResourceKey<Biome> GRAPEVINE_SHRUBLANDS = com.haugen.redux.registry.ReduxBiomes.GRAPEVINE_SHRUBLANDS;
    private ReduxBiomes() {}
}
