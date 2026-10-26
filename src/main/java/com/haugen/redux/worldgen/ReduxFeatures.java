package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.feature.LeveledRandomPatch;
import com.haugen.redux.worldgen.feature.LeveledRandomPatchConfig;
import com.haugen.redux.worldgen.feature.ReduxDeltaFeature;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.configurations.DeltaFeatureConfiguration;

public final class ReduxFeatures {
	private ReduxFeatures() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("water_delta_feature"), new ReduxDeltaFeature(DeltaFeatureConfiguration.CODEC));
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("leveled_random_patch_feature"), new LeveledRandomPatch(LeveledRandomPatchConfig.CODEC));
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("themed_landscape"), new ThemedLandscapeFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("stone_pillars"), new StonePillarFeature());
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("grapevine_fields_vegetation"), new GrapevineVegetationFeature());
	}
}
