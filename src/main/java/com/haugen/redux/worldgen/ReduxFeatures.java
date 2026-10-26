package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ReduxFeatures {
	private ReduxFeatures() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("themed_landscape"), new ThemedLandscapeFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("stone_pillars"), new StonePillarFeature());
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("grapevine_fields_vegetation"), new GrapevineVegetationFeature(false));
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("grapevine_shrublands_vegetation"), new GrapevineVegetationFeature(true));
	}
}
