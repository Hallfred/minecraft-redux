package com.haugen.redux;

import com.haugen.redux.content.mobs.MobsContent;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.dye.DyeContent;
import com.haugen.redux.content.ocean.AlligatorSpawning;
import com.haugen.redux.content.ocean.NautilusContent;
import com.haugen.redux.content.sightings.HerobrineSightings;
import com.haugen.redux.content.spear.SpearContent;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.content.enchantment.MendingRepair;
import com.haugen.redux.content.village.VillageDefense;
import com.haugen.redux.item.ReduxItemGroups;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxDataComponents;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.registry.ReduxItems;
import com.haugen.redux.worldgen.ReduxWorldGeneration;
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

    public static String stringId(String path) {
        return id(path).toString();
    }

    @Override
    public void onInitialize() {
        ReduxDataComponents.register();
        registerMobContent();
        registerWorldContent();
        registerGameplay();
        LOGGER.info("Initialized {}", MOD_ID);
    }

    /** Registry owners run before features and gameplay callbacks reference them. */
    private static void registerMobContent() {
        MobsContent.register();
        // Entity types and attributes must exist before feature content uses them.
        ReduxEntities.registerAdditionalAttributes();
        MobsContent.registerWildlife();
        HerobrineSightings.register();
        NautilusContent.register();
        AlligatorSpawning.registerBiomeSpawns();
        ReduxItems.registerAlligatorSpawnEgg();
    }

    private static void registerWorldContent() {
        ReduxBlocks.register();
        WoodContent.register();
        StoneContent.register();
        DyeContent.register();
        ReduxItemGroups.register();
        com.haugen.redux.content.plant.ReduxPlants.register();
        com.haugen.redux.content.biome.ThemedBlocks.register();
        DropBlocks.register();
        DropMobs.register();
        ReduxWorldGeneration.register();
        com.haugen.redux.worldgen.StructureLocateSearch.register();
        com.haugen.redux.worldgen.ExplorationMaps.register();
    }

    private static void registerGameplay() {
        com.haugen.redux.content.titanium.TitaniumContent.register();
        com.haugen.redux.content.blackbronze.BlackBronzeContent.register();
        com.haugen.redux.content.steel.SteelContent.register();
        SpearContent.register();
        com.haugen.redux.content.food.FoodContent.register();
        com.haugen.redux.content.food.FishingContent.register();
        MendingRepair.register();
        VillageDefense.register();
    }
}
