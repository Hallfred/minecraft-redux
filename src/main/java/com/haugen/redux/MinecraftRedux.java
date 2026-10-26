package com.haugen.redux;

import com.haugen.redux.content.mobs.MobsContent;
import com.haugen.redux.content.ocean.AlligatorSpawning;
import com.haugen.redux.content.ocean.NautilusContent;
import com.haugen.redux.content.ocean.OceanCreeperContent;
import com.haugen.redux.content.plant.ReduxPlants;
import com.haugen.redux.content.sightings.HerobrineSightings;
import com.haugen.redux.content.spear.SpearContent;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.item.ReduxItemGroups;
import com.haugen.redux.registry.AlligatorItems;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.worldgen.ReduxWorldGeneration;
import com.haugen.redux.worldgen.tree.ReduxTreePlacers;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MinecraftRedux implements ModInitializer {
    public static final String MOD_ID = "minecraft-redux";

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        MobsContent.register();
        // Entity types and attributes must exist before feature content uses them.
        ReduxEntities.register();
        com.haugen.redux.content.mobs.WildlifeContent.register();
        HerobrineSightings.register();
        NautilusContent.register();
        OceanCreeperContent.register();
        AlligatorSpawning.registerBiomeSpawns();
        AlligatorItems.register();
        ReduxTreePlacers.register();
        ReduxBlocks.register();
        WoodContent.register();
        StoneContent.register();
        ReduxItemGroups.register();
        ReduxPlants.register();
        com.haugen.redux.content.biome.ThemedBlocks.register();
        com.haugen.redux.content.biome.BiomeEnvironment.register();
        com.haugen.redux.block.ReduxBlocks.initialize();
        com.haugen.redux.registry.ReduxWorldGen.bootstrap();
        ReduxCommonContent.bootstrap();
        com.haugen.redux.worldgen.ReduxFeatures.initialize();
        ReduxWorldGeneration.register();
        SpearContent.register();
        LOGGER.info("Initialized {}", MOD_ID);
    }
}
