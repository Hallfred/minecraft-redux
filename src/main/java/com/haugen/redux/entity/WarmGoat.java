package com.haugen.redux.entity;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/** Coat variant on vanilla goats; shared by spawn logic, persistence, and the renderer. */
public interface WarmGoat {
	TagKey<Biome> SPAWNS_WARM_GOATS = TagKey.create(Registries.BIOME, MinecraftRedux.id("spawns_warm_goats"));
	String SAVE_KEY = "minecraft-redux:WarmGoat";

	boolean redux$isWarmGoat();

	void redux$setWarmGoat(boolean warm);
}
