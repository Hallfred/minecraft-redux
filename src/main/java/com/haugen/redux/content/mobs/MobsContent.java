package com.haugen.redux.content.mobs;

import com.haugen.redux.event.AddItemGroupEntriesEvent;
import com.haugen.redux.event.fabric.FabricReloadListener;
import com.haugen.redux.event.item.RegisterBrewingRecipesEvent;
import com.haugen.redux.event.lifecycle.*;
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
        FriendsAndFoes.init();
        initEvents();
        FriendsAndFoes.lateInit();

    }

    private static void initEvents() {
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
