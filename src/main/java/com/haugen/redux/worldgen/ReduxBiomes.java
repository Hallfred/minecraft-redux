package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

public final class ReduxBiomes {
	public static final ResourceKey<Biome> GRAPEVINE_FIELDS = key("grapevine_fields");
	public static final ResourceKey<Biome> GRAPEVINE_SHRUBLANDS = key("grapevine_shrublands");

	private ReduxBiomes() {
	}

	private static ResourceKey<Biome> key(String name) {
		return ResourceKey.create(Registries.BIOME, MinecraftRedux.id(name));
	}
}
