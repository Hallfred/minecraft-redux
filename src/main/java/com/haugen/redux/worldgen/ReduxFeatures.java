package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.feature.LeveledRandomPatch;
import com.haugen.redux.worldgen.feature.LeveledRandomPatchConfig;
import com.haugen.redux.worldgen.feature.ReduxDeltaFeature;
import com.haugen.redux.worldgen.feature.FeatureSequence;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.configurations.DeltaFeatureConfiguration;

public final class ReduxFeatures {
	private ReduxFeatures() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("water_delta_feature"), new ReduxDeltaFeature(DeltaFeatureConfiguration.CODEC));
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("leveled_random_patch_feature"), new LeveledRandomPatch(LeveledRandomPatchConfig.CODEC));
		Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("landscape_component"), new LandscapeFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("cave_surface"), new CaveSurfaceFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("small_dripleaf"), new SmallDripleafFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("stone_pillars"), new StonePillarFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("fallen_log"), new com.haugen.redux.worldgen.feature.FallenLogFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("sulfur_pool"), new com.haugen.redux.worldgen.feature.SulfurPoolFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("feature_sequence"), new FeatureSequence());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("sulfur_spire"), new SulfurSpireFeature());
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("marsh_roots"), new com.haugen.redux.worldgen.feature.MarshRootsFeature());
        com.haugen.redux.worldgen.feature.DeadCoralFeatures.register();
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("reef_spire"), new com.haugen.redux.worldgen.feature.ReefFormationFeature(false));
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("reef_arch"), new com.haugen.redux.worldgen.feature.ReefFormationFeature(true));
	}
}
