package com.haugen.redux.content.mobs;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.Vulture;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.entity.event.IllusionerOnEntitySpawn;
import com.haugen.redux.event.AddItemGroupEntriesEvent;
import com.haugen.redux.event.entity.EntitySpawnEvent;
import com.haugen.redux.event.fabric.FabricReloadListener;
import com.haugen.redux.event.item.RegisterBrewingRecipesEvent;
import com.haugen.redux.item.ReduxItemGroups;
import com.haugen.redux.network.MessageHandler;
import com.haugen.redux.network.packet.EntityAnimationsSyncPacket;
import com.haugen.redux.registry.*;
import com.haugen.redux.util.ServerWorldSpawnersUtil;
import com.haugen.redux.worldgen.spawner.IceologerSpawner;
import com.haugen.redux.worldgen.spawner.IllusionerSpawner;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

public final class MobsContent {
    public static void register() {
        initRegistries();
        initEvents();
        ReduxBlockEntityTypes.lateInit();

    }

    public static void registerWildlife() {
        List<Item> eggs = List.of(
                egg("bass", ReduxEntities.BASS, 0x667344, 0xB4C395),
                egg("catfish", ReduxEntities.CATFISH, 0x4D5548, 0xADA78A),
                egg("lizard", ReduxEntities.LIZARD, 0x688245, 0xC5B276),
                egg("vulture", ReduxEntities.VULTURE, 0x473D36, 0xCDA7A0));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> eggs.forEach(entries::accept));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(ReduxItems.BASS_BUCKET);
            entries.accept(ReduxItems.CATFISH_BUCKET);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            for (Item item : List.of(ReduxItems.BASS, ReduxItems.CATFISH,
                    ReduxItems.LIZARD_TAIL, ReduxItems.COOKED_LIZARD_TAIL,
                    ReduxItems.COOKED_EGG))
                entries.accept(item);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> entries.accept(ReduxBlocks.ALLIGATOR_EGG));

        SpawnPlacements.register(ReduxEntities.BASS, SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MobsContent::checkFishSpawnRules);
        SpawnPlacements.register(ReduxEntities.CATFISH, SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MobsContent::checkFishSpawnRules);
        SpawnPlacements.register(ReduxEntities.LIZARD, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MobsContent::checkReptileSpawnRules);
        SpawnPlacements.register(ReduxEntities.VULTURE, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Vulture::checkVultureSpawnRules);

        addSpawn(ReduxTags.Biomes.HAS_BASS, ReduxTags.Biomes.BLACKLIST_BASS, MobCategory.WATER_AMBIENT, ReduxEntities.BASS, 10, 2, 5);
        addSpawn(ReduxTags.Biomes.HAS_CATFISH, ReduxTags.Biomes.BLACKLIST_CATFISH, MobCategory.WATER_AMBIENT, ReduxEntities.CATFISH, 5, 1, 2);
        addSpawn(ReduxTags.Biomes.HAS_LIZARD, ReduxTags.Biomes.BLACKLIST_LIZARD, MobCategory.CREATURE, ReduxEntities.LIZARD, 5, 1, 2);
        addSpawn(ReduxTags.Biomes.HAS_VULTURE, ReduxTags.Biomes.BLACKLIST_VULTURE, MobCategory.CREATURE, ReduxEntities.VULTURE, 2, 1, 2);
    }

    private static Item egg(String name, EntityType<? extends Mob> type, int background, int spots) {
        return ReduxItems.register(name + "_spawn_egg", new SpawnEggItem(type, background, spots, new Item.Properties()));
    }

    private static void addSpawn(TagKey<Biome> biomes, TagKey<Biome> blacklist,
                                 MobCategory category, EntityType<? extends Mob> type, int weight, int min, int max) {
        BiomeModifications.addSpawn(BiomeSelectors.tag(biomes).and(context -> !context.hasTag(blacklist)),
                category, type, weight, min, max);
    }

    private static boolean checkFishSpawnRules(EntityType<? extends Mob> type, ServerLevelAccessor level,
                                               MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getFluidState(pos).is(FluidTags.WATER)
                && level.getFluidState(pos.above()).is(FluidTags.WATER)
                && level.getFluidState(pos.below()).is(FluidTags.WATER);
    }

    private static boolean checkReptileSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level,
                                                  MobSpawnType reason, BlockPos pos, RandomSource random) {
        var ground = level.getBlockState(pos.below());
        return (ground.is(net.minecraft.tags.BlockTags.DIRT) || ground.is(net.minecraft.tags.BlockTags.SAND)
                || ground.is(net.minecraft.tags.BlockTags.TERRACOTTA))
                && level.getRawBrightness(pos, 0) > 8;
    }

    private static void initRegistries() {

        AddItemGroupEntriesEvent.EVENT.addListener(ReduxItemGroups::addItemGroupEntries);
        EntitySpawnEvent.EVENT.addListener(IllusionerOnEntitySpawn::handleEntitySpawn);

        ReduxActivities.ACTIVITIES.init();

        ReduxArmorMaterials.ARMOR_MATERIALS.init();

        ReduxBlocks.BLOCKS.init();
        ReduxCriterias.CRITERIAS.init();
        ReduxEntityDataSerializers.init();
        ReduxEntities.ENTITY_TYPES.init();
        ReduxItems.ITEMS.init();
        ReduxMemoryModuleTypes.MEMORY_MODULE_TYPES.init();
        ReduxParticleTypes.PARTICLE_TYPES.init();
        ReduxPotions.POTIONS.init();
        ReduxSensorTypes.SENSOR_TYPES.init();
        ReduxSoundEvents.SOUND_EVENTS.init();
        ReduxStatusEffects.STATUS_EFFECTS.init();
        ReduxStructureProcessorTypes.init();
        ReduxStructureTypes.STRUCTURE_TYPES.init();

    }

    private static void initEvents() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            AnimationLoader.INSTANCE.clear();
            EntityAnimationsSyncPacket.clearEncodedCache();
        });
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
                new FabricReloadListener(MinecraftRedux.id("entity_animations"), AnimationLoader.INSTANCE));

        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) ->
                EntityAnimationsSyncPacket.sendToClient(player));

        ServerWorldEvents.LOAD.register(((server, world) -> {

            if (
                    world.isClientSide()

                            || world.dimensionTypeRegistration() != BuiltinDimensionTypes.OVERWORLD

            ) {
                return;
            }

            ServerWorldSpawnersUtil.register(world, new IceologerSpawner());
            ServerWorldSpawnersUtil.register(world, new IllusionerSpawner());
        }));

        ReduxRecipes.registerBrewingRecipes(new RegisterBrewingRecipesEvent((input, item, output) ->
                FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> builder.addMix(input, item, output))));

        ReduxEntities.registerEntityAttributes();
        ReduxEntities.registerEntitySpawnRestrictions();
        ReduxEntities.addSpawnBiomeModifications();

        MessageHandler.init();
        ReduxItems.registerSpawnEggs();

        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((itemGroup, entries) ->
                AddItemGroupEntriesEvent.EVENT.invoke(
                        new AddItemGroupEntriesEvent(
                                AddItemGroupEntriesEvent.Type.toType(BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(itemGroup).orElse(null)),
                                itemGroup,
                                itemGroup.hasAnyItems(),
                                entries::accept
                        )
                )
        );
    }

}
