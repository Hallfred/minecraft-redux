package com.haugen.redux;

import net.fabricmc.api.ModInitializer;
import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.worldgen.ReduxFeatures;

import net.minecraft.resources.ResourceLocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MinecraftRedux implements ModInitializer {
	public static final String MOD_ID = "minecraft-redux";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ReduxBlocks.initialize();
		com.haugen.redux.registry.ReduxWorldGen.bootstrap();
		ReduxCommonContent.bootstrap();
		ReduxFeatures.initialize();
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
