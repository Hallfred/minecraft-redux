package com.haugen.redux.content.mobs;

import com.haugen.redux.entity.Vulture;
import com.haugen.redux.registry.*;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Registration glue for the integrated fish, reptiles, and vulture.
 */
public final class WildlifeContent {
    private WildlifeContent() {
    }

    private static Item egg(String name, EntityType<? extends Mob> type, int background, int spots) {
        return ReduxItems.register(name + "_spawn_egg", new SpawnEggItem(type, background, spots, new Item.Properties()));
    }

    public static void register() {
        ReduxSoundEvents.SOUND_EVENTS.init();
        List<Item> eggs = List.of(
                egg("bass", ReduxEntities.BASS, 0x667344, 0xB4C395),
                egg("catfish", ReduxEntities.CATFISH, 0x4D5548, 0xADA78A),
                egg("lizard", ReduxEntities.LIZARD, 0x688245, 0xC5B276),
                egg("tortoise", ReduxEntities.TORTOISE, 0x705B39, 0xB1A272),
                egg("vulture", ReduxEntities.VULTURE, 0x473D36, 0xCDA7A0));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> eggs.forEach(entries::accept));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(ReduxItems.BASS_BUCKET);
            entries.accept(ReduxItems.CATFISH_BUCKET);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            for (Item item : List.of(ReduxItems.BASS, ReduxItems.COOKED_BASS, ReduxItems.CATFISH,
                    ReduxItems.COOKED_CATFISH, ReduxItems.LIZARD_TAIL, ReduxItems.COOKED_LIZARD_TAIL,
                    ReduxItems.COOKED_EGG))
                entries.accept(item);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.accept(ReduxBlocks.ALLIGATOR_EGG);
            entries.accept(ReduxBlocks.TORTOISE_EGG);
        });

        SpawnPlacements.register(ReduxEntities.BASS, SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildlifeContent::checkFishSpawnRules);
        SpawnPlacements.register(ReduxEntities.CATFISH, SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildlifeContent::checkFishSpawnRules);
        SpawnPlacements.register(ReduxEntities.LIZARD, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildlifeContent::checkReptileSpawnRules);
        SpawnPlacements.register(ReduxEntities.TORTOISE, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildlifeContent::checkReptileSpawnRules);
        SpawnPlacements.register(ReduxEntities.VULTURE, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Vulture::checkVultureSpawnRules);

        addSpawn(ReduxTags.Biomes.HAS_BASS, ReduxTags.Biomes.BLACKLIST_BASS, MobCategory.WATER_AMBIENT, ReduxEntities.BASS, 10, 2, 5);
        addSpawn(ReduxTags.Biomes.HAS_CATFISH, ReduxTags.Biomes.BLACKLIST_CATFISH, MobCategory.WATER_AMBIENT, ReduxEntities.CATFISH, 5, 1, 2);
        addSpawn(ReduxTags.Biomes.HAS_LIZARD, ReduxTags.Biomes.BLACKLIST_LIZARD, MobCategory.CREATURE, ReduxEntities.LIZARD, 5, 1, 2);
        addSpawn(ReduxTags.Biomes.HAS_TORTOISE, ReduxTags.Biomes.BLACKLIST_TORTOISE, MobCategory.CREATURE, ReduxEntities.TORTOISE, 3, 1, 2);
        addSpawn(ReduxTags.Biomes.HAS_VULTURE, ReduxTags.Biomes.BLACKLIST_VULTURE, MobCategory.CREATURE, ReduxEntities.VULTURE, 2, 1, 2);
    }

    private static void addSpawn(net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> biomes,
                                 net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> blacklist,
                                 MobCategory category, EntityType<? extends Mob> type, int weight, int min, int max) {
        BiomeModifications.addSpawn(BiomeSelectors.tag(biomes).and(context -> !context.hasTag(blacklist)),
                category, type, weight, min, max);
    }

    public static boolean checkFishSpawnRules(EntityType<? extends Mob> type, ServerLevelAccessor level,
                                              MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getFluidState(pos).is(FluidTags.WATER)
                && level.getFluidState(pos.above()).is(FluidTags.WATER)
                && level.getFluidState(pos.below()).is(FluidTags.WATER);
    }

    public static boolean checkReptileSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level,
                                                 MobSpawnType reason, BlockPos pos, RandomSource random) {
        var ground = level.getBlockState(pos.below());
        return (ground.is(net.minecraft.tags.BlockTags.DIRT) || ground.is(net.minecraft.tags.BlockTags.SAND)
                || ground.is(net.minecraft.tags.BlockTags.TERRACOTTA))
                && level.getRawBrightness(pos, 0) > 8;
    }
}
