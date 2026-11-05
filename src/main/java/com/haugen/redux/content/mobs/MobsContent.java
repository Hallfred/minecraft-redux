package com.haugen.redux.content.mobs;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.entity.event.IllusionerOnEntitySpawn;
import com.haugen.redux.event.AddItemGroupEntriesEvent;
import com.haugen.redux.event.entity.EntitySpawnEvent;
import com.haugen.redux.event.fabric.FabricReloadListener;
import com.haugen.redux.event.item.RegisterBrewingRecipesEvent;
import com.haugen.redux.event.lifecycle.*;
import com.haugen.redux.item.ReduxItemGroups;
import com.haugen.redux.network.MessageHandler;
import com.haugen.redux.network.packet.EntityAnimationsSyncPacket;
import com.haugen.redux.registry.*;
import com.haugen.redux.util.ServerWorldSpawnersUtil;
import com.haugen.redux.worldgen.spawner.IceologerSpawner;
import com.haugen.redux.worldgen.spawner.IllusionerSpawner;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;

public final class MobsContent {
    public static void register() {
        initRegistries();
        initEvents();
        ReduxBlockEntityTypes.lateInit();

    }

    private static void initRegistries() {
        RegisterReloadListenerEvent.EVENT.addListener(MobsContent::registerServerDataListeners);
        SetupEvent.EVENT.addListener(MobsContent::setup);

        SetupEvent.EVENT.addListener(ReduxItems::registerSpawnEggs);

        DatapackSyncEvent.EVENT.addListener(EntityAnimationsSyncPacket::sendToClient);
        RegisterEntityAttributesEvent.EVENT.addListener(ReduxEntities::registerEntityAttributes);
        RegisterEntitySpawnRestrictionsEvent.EVENT.addListener(ReduxEntities::registerEntitySpawnRestrictions);
        AddSpawnBiomeModificationsEvent.EVENT.addListener(ReduxEntities::addSpawnBiomeModifications);
        RegisterBrewingRecipesEvent.EVENT.addListener(ReduxRecipes::registerBrewingRecipes);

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

    private static void registerServerDataListeners(final RegisterReloadListenerEvent event) {
        event.register(MinecraftRedux.id("entity_animations"), AnimationLoader.INSTANCE);
    }

    private static void setup(final SetupEvent event) {
        MessageHandler.init();
    }

    private static void initEvents() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            AnimationLoader.INSTANCE.clear();
            EntityAnimationsSyncPacket.clearEncodedCache();
        });
        RegisterReloadListenerEvent.EVENT.invoke(new RegisterReloadListenerEvent((id, listener) -> ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new FabricReloadListener(id, listener))));

        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) ->
                DatapackSyncEvent.EVENT.invoke(new DatapackSyncEvent(player)));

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

        RegisterBrewingRecipesEvent.EVENT.invoke(new RegisterBrewingRecipesEvent((input, item, output) ->
                FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> builder.addMix(input, item, output))));

        RegisterFlammabilityEvent.EVENT.invoke(new RegisterFlammabilityEvent(FlammableBlockRegistry.getDefaultInstance()::add));
        RegisterEntityAttributesEvent.EVENT.invoke(new RegisterEntityAttributesEvent(FabricDefaultAttributeRegistry::register));
        RegisterEntitySpawnRestrictionsEvent.EVENT.invoke(new RegisterEntitySpawnRestrictionsEvent(MobsContent::registerPlacement));
        AddSpawnBiomeModificationsEvent.EVENT.invoke(new AddSpawnBiomeModificationsEvent((tag, spawnGroup, entityType, weight, minGroupSize, maxGroupSize) -> BiomeModifications.addSpawn(biomeSelector -> biomeSelector.hasTag(tag) && biomeSelector.hasTag(BiomeTags.IS_OVERWORLD), spawnGroup, entityType, weight, minGroupSize, maxGroupSize)));

        SetupEvent.EVENT.invoke(new SetupEvent(Runnable::run));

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

    private static <T extends Mob> void registerPlacement(
            EntityType<T> type,
            RegisterEntitySpawnRestrictionsEvent.Placement<T> placement
    ) {
        SpawnPlacements.register(type, placement.location(), placement.heightmap(), placement.predicate());
    }

}
