package com.haugen.redux.content.mobs;

import com.haugen.redux.compat.platform.PlatformHooks;
import com.haugen.redux.config.FriendsAndFoesConfig;
import com.haugen.redux.content.mobs.variant.MoobloomVariantManager;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.entity.event.IllusionerOnEntitySpawn;
import com.haugen.redux.event.AddItemGroupEntriesEvent;
import com.haugen.redux.event.entity.EntitySpawnEvent;
import com.haugen.redux.event.item.RegisterBrewingRecipesEvent;
import com.haugen.redux.event.lifecycle.*;
import com.haugen.redux.item.FriendsAndFoesItemGroups;
import com.haugen.redux.network.MessageHandler;
import com.haugen.redux.network.packet.EntityAnimationsSyncPacket;
import com.haugen.redux.network.packet.MoobloomVariantsSyncPacket;
import com.haugen.redux.registry.*;
import com.haugen.redux.registry.tag.FriendsAndFoesTags;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FriendsAndFoes {
    public static final String MOD_ID = com.haugen.redux.MinecraftRedux.MOD_ID;
    private static final Logger LOGGER = LoggerFactory.getLogger(FriendsAndFoes.MOD_ID);
    private static final FriendsAndFoesConfig CONFIG = new FriendsAndFoesConfig();

    public static ResourceLocation makeID(String path) {
        return ResourceLocation.fromNamespaceAndPath(
                MOD_ID,
                path
        );
    }

    public static String makeStringID(String name) {
        return MOD_ID + ":" + name;
    }

    public static ResourceLocation makeNamespacedId(String id) {
        return ResourceLocation.tryParse(
                id
        );
    }

    public static FriendsAndFoesConfig getConfig() {
        return CONFIG;
    }

    public static Logger getLogger() {
        return LOGGER;
    }

    public static void init() {
        FriendsAndFoesTags.init();
        FriendsAndFoesConfig.load();

        RegisterReloadListenerEvent.EVENT.addListener(FriendsAndFoes::registerServerDataListeners);
        SetupEvent.EVENT.addListener(FriendsAndFoes::setup);

        SetupEvent.EVENT.addListener(FriendsAndFoesItems::registerSpawnEggs);

        DatapackSyncEvent.EVENT.addListener(MoobloomVariantsSyncPacket::sendToClient);
        DatapackSyncEvent.EVENT.addListener(EntityAnimationsSyncPacket::sendToClient);
        RegisterEntityAttributesEvent.EVENT.addListener(FriendsAndFoesEntityTypes::registerEntityAttributes);
        RegisterEntitySpawnRestrictionsEvent.EVENT.addListener(FriendsAndFoesEntityTypes::registerEntitySpawnRestrictions);
        AddSpawnBiomeModificationsEvent.EVENT.addListener(FriendsAndFoesEntityTypes::addSpawnBiomeModifications);
        RegisterBrewingRecipesEvent.EVENT.addListener(FriendsAndFoesRecipes::registerBrewingRecipes);


        AddItemGroupEntriesEvent.EVENT.addListener(FriendsAndFoesItemGroups::addItemGroupEntries);
        EntitySpawnEvent.EVENT.addListener(IllusionerOnEntitySpawn::handleEntitySpawn);

        FriendsAndFoesActivities.ACTIVITIES.init();

        FriendsAndFoesArmorMaterials.ARMOR_MATERIALS.init();

        FriendsAndFoesBlocks.BLOCKS.init();
        FriendsAndFoesCriterias.CRITERIAS.init();
        FriendsAndFoesEntityDataSerializers.init();
        FriendsAndFoesEntityTypes.ENTITY_TYPES.init();
        FriendsAndFoesItems.ITEMS.init();
        FriendsAndFoesMemoryModuleTypes.MEMORY_MODULE_TYPES.init();
        FriendsAndFoesParticleTypes.PARTICLE_TYPES.init();
        FriendsAndFoesPotions.POTIONS.init();
        FriendsAndFoesSensorTypes.SENSOR_TYPES.init();
        FriendsAndFoesSoundEvents.SOUND_EVENTS.init();
        FriendsAndFoesStatusEffects.STATUS_EFFECTS.init();
        FriendsAndFoesStructureProcessorTypes.STRUCTURE_PROCESSOR.init();
        FriendsAndFoesStructureProcessorTypes.init();
        FriendsAndFoesStructureTypes.STRUCTURE_TYPES.init();

    }

    public static void lateInit() {
        FriendsAndFoesBlockEntityTypes.lateInit();
        FriendsAndFoesItems.registerCompostableItems();
        PlatformHooks.BIOME_MODIFICATIONS.addButtercupFeature();
    }

    private static void registerServerDataListeners(final RegisterReloadListenerEvent event) {
        event.register(FriendsAndFoes.makeID("moobloom_variants"), MoobloomVariantManager.MOOBLOOM_VARIANT_MANAGER);
        event.register(FriendsAndFoes.makeID("entity_animations"), AnimationLoader.INSTANCE);
    }

    private static void setup(final SetupEvent event) {
        MessageHandler.init();
    }
}
