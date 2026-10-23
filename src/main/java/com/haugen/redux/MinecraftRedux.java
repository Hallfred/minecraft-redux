package com.haugen.redux;

import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.entity.AlligatorSpawning;
import com.haugen.redux.entity.HerobrineSightings;
import com.haugen.redux.entity.OceanCreeperContent;
import com.haugen.redux.entity.ReduxEntities;
import com.haugen.redux.item.AlligatorItems;
import com.haugen.redux.mobs.MobsContent;
import com.haugen.redux.nautilus.NautilusContent;
import com.haugen.redux.spear.SpearContent;
import com.haugen.redux.plant.ReduxPlants;
import com.haugen.redux.worldgen.ReduxWorldGeneration;
import com.haugen.redux.worldgen.tree.ReduxTreePlacers;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MinecraftRedux implements ModInitializer {
	public static final String MOD_ID = "minecraft-redux";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		MobsContent.register();
		// Entity types and attributes must exist before feature content uses them.
		ReduxEntities.register();
		HerobrineSightings.register();
		NautilusContent.register();
		OceanCreeperContent.register();
		AlligatorSpawning.registerBiomeSpawns();
		AlligatorItems.register();
		ReduxTreePlacers.register();
		ReduxBlocks.register();
		ReduxPlants.register();
		ReduxWorldGeneration.register();
		SpearContent.register();
		LOGGER.info("Initialized {}", MOD_ID);
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
