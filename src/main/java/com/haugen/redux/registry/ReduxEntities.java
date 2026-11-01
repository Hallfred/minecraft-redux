package com.haugen.redux.registry;

import com.haugen.redux.compat.platform.CustomSpawnGroup;
import com.haugen.redux.compat.version.VersionedEntityTypeResourceId;
import com.haugen.redux.content.ocean.AlligatorSpawning;
import com.haugen.redux.entity.*;
import com.haugen.redux.entity.projectile.EnderBullet;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.level.biome.Biomes;
import com.haugen.redux.entity.base.BaseCreeper;
import com.haugen.redux.entity.base.WaterCreeper;
import com.haugen.redux.entity.custom.PufferfishCreeper;
import com.haugen.redux.entity.nautilus.AbstractNautilus;
import com.haugen.redux.entity.nautilus.Nautilus;
import com.haugen.redux.entity.nautilus.ZombieNautilus;
import com.haugen.redux.event.lifecycle.AddSpawnBiomeModificationsEvent;
import com.haugen.redux.event.lifecycle.RegisterEntityAttributesEvent;
import com.haugen.redux.event.lifecycle.RegisterEntitySpawnRestrictionsEvent;
import com.haugen.redux.MinecraftRedux;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.SharedConstants;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ReduxEntities {
    public static final EntityType<Herobrine> HEROBRINE = register("herobrine",
            EntityType.Builder.of(Herobrine::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8)
                    .fireImmune().noSave());
    public static final EntityType<ZombieNautilus> ZOMBIE_NAUTILUS = register("zombie_nautilus",
            EntityType.Builder.of(ZombieNautilus::new, MobCategory.MONSTER)
                    .sized(0.875F, 0.95F).passengerAttachments(1.1375F).eyeHeight(0.2751F).clientTrackingRange(10));
    public static final EntityType<Nautilus> NAUTILUS = register("nautilus",
            FabricEntityType.Builder.createMob(Nautilus::new, MobCategory.WATER_CREATURE,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                    AbstractNautilus::checkNautilusSpawnRules))
                    .sized(0.875F, 0.95F).passengerAttachments(1.1375F).eyeHeight(0.2751F).clientTrackingRange(10));
    public static final EntityType<AlligatorEntity> ALLIGATOR = register("alligator",
            FabricEntityType.Builder.createMob(AlligatorEntity::new, MobCategory.CREATURE,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.ON_GROUND,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AlligatorSpawning::canSpawnOnBank))
                    .sized(1.4F, 0.9F));
    public static final EntityType<EndEnderman> END_ENDERMAN = register("end_enderman",
            FabricEntityType.Builder.createMob(EndEnderman::new, MobCategory.MONSTER,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.ON_GROUND,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EndEnderman::checkMonsterSpawnRules))
                    .sized(0.6F, 2.5F).fireImmune().eyeHeight(2.35F));
    public static final EntityType<EndIslandsEnderman> END_ISLANDS_ENDERMAN = register("end_islands_enderman",
            FabricEntityType.Builder.createMob(EndIslandsEnderman::new, MobCategory.MONSTER,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.ON_GROUND,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EndIslandsEnderman::checkMonsterSpawnRules))
                    .sized(0.9F, 4.5F).fireImmune().eyeHeight(4.1F));
    public static final EntityType<EnderBullet> ENDER_BULLET = register("ender_bullet",
            EntityType.Builder.<EnderBullet>of(
                    EnderBullet::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F).clientTrackingRange(8).updateInterval(1));
    public static final EntityType<PufferfishCreeper> OCEAN_CREEPER = register("ocean_creeper",
            FabricEntityType.Builder.createMob(PufferfishCreeper.ofPufferfish(OceanCreeper.OCEAN),
                            MobCategory.MONSTER,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.IN_WATER,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WaterCreeper::checkWaterSpawnRules))
                    .sized(0.7F, 1.7F));
    public static final EntityType<Bass> BASS = register("bass", EntityType.Builder.of(Bass::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.4F).clientTrackingRange(4));
    public static final EntityType<Catfish> CATFISH = register("catfish", EntityType.Builder.of(Catfish::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.4F).clientTrackingRange(4));
    public static final EntityType<Lizard> LIZARD = register("lizard", EntityType.Builder.of(Lizard::new, MobCategory.CREATURE).sized(0.8F, 0.5F).clientTrackingRange(10));
    public static final EntityType<Vulture> VULTURE = register("vulture", EntityType.Builder.of(Vulture::new, MobCategory.CREATURE).sized(0.9F, 0.5F).clientTrackingRange(10));

    public static final ResourcefulRegistry<EntityType<?>> ENTITY_TYPES = ResourcefulRegistries.create(BuiltInRegistries.ENTITY_TYPE, MinecraftRedux.MOD_ID);
    public static final RegistryEntry<EntityType<BarnacleEntity>> BARNACLE;
    public static final RegistryEntry<EntityType<PenguinEntity>> PENGUIN;
    public static final RegistryEntry<EntityType<CopperGolemEntity>> COPPER_GOLEM;
    public static final RegistryEntry<EntityType<CrabEntity>> CRAB;
    public static final RegistryEntry<EntityType<GlareEntity>> GLARE;
    public static final RegistryEntry<EntityType<IceologerEntity>> ICEOLOGER;
    public static final RegistryEntry<EntityType<IllusionerEntity>> ILLUSIONER;
    public static final RegistryEntry<EntityType<IceologerIceChunkEntity>> ICE_CHUNK;
    public static final RegistryEntry<EntityType<MaulerEntity>> MAULER;
    public static final RegistryEntry<EntityType<RascalEntity>> RASCAL;
    public static final RegistryEntry<EntityType<TuffGolemEntity>> TUFF_GOLEM;
    public static final RegistryEntry<EntityType<WildfireEntity>> WILDFIRE;
    public static final RegistryEntry<EntityType<PlayerIllusionEntity>> PLAYER_ILLUSION;
    public static boolean previousUseChoiceTypeRegistrations = SharedConstants.CHECK_DATA_FIXER_SCHEMA;

    static {
        SharedConstants.CHECK_DATA_FIXER_SCHEMA = false;
        BARNACLE = ENTITY_TYPES.register("barnacle", () -> EntityType.Builder.of(BarnacleEntity::new, MobCategory.MONSTER).sized(1.353F * BarnacleEntity.SCALE, 0.6F * BarnacleEntity.SCALE).eyeHeight(0.75F).clientTrackingRange(10).build(VersionedEntityTypeResourceId.create("barnacle")));
        PENGUIN = ENTITY_TYPES.register("penguin", () -> EntityType.Builder.of(PenguinEntity::new, MobCategory.CREATURE).sized(0.875F, 1.1875F).clientTrackingRange(10).build(VersionedEntityTypeResourceId.create("penguin")));

        COPPER_GOLEM = ENTITY_TYPES.register("copper_golem", () -> EntityType.Builder.of(CopperGolemEntity::new, MobCategory.MISC).sized(0.75F, 1.375F).eyeHeight(0.75F).clientTrackingRange(10).build(VersionedEntityTypeResourceId.create("copper_golem")));

        CRAB = ENTITY_TYPES.register("crab", () -> EntityType.Builder.of(CrabEntity::new, MobCategory.CREATURE).sized(0.875F, 0.5625F).clientTrackingRange(10).build(VersionedEntityTypeResourceId.create("crab")));
        GLARE = ENTITY_TYPES.register("glare", () -> EntityType.Builder.of(GlareEntity::new, CustomSpawnGroup.getGlaresCategory()).sized(0.875F, 1.1875F).clientTrackingRange(8).updateInterval(2).build(VersionedEntityTypeResourceId.create("glare")));
        ICEOLOGER = ENTITY_TYPES.register("iceologer", () -> EntityType.Builder.of(IceologerEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).passengerAttachments(2.0F).ridingOffset(-0.6F).clientTrackingRange(10).build(VersionedEntityTypeResourceId.create("iceologer")));
        ILLUSIONER = ENTITY_TYPES.register("illusioner", () -> EntityType.Builder.of(IllusionerEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).passengerAttachments(2.0F).ridingOffset(-0.6F).clientTrackingRange(8).build(VersionedEntityTypeResourceId.create("illusioner")));
        ICE_CHUNK = ENTITY_TYPES.register("ice_chunk", () -> EntityType.Builder.of(IceologerIceChunkEntity::new, MobCategory.MISC).fireImmune().sized(2.5F, 1.0F).clientTrackingRange(6).build(VersionedEntityTypeResourceId.create("ice_chunk")));
        MAULER = ENTITY_TYPES.register("mauler", () -> EntityType.Builder.of(MaulerEntity::new, MobCategory.CREATURE).sized(0.5625F, 0.5625F).clientTrackingRange(10).build(VersionedEntityTypeResourceId.create("mauler")));
        RASCAL = ENTITY_TYPES.register("rascal", () -> EntityType.Builder.of(RascalEntity::new, CustomSpawnGroup.getRascalsCategory()).sized(0.9F, 1.25F).clientTrackingRange(10).canSpawnFarFromPlayer().build(VersionedEntityTypeResourceId.create("rascal")));
        TUFF_GOLEM = ENTITY_TYPES.register("tuff_golem", () -> EntityType.Builder.of(TuffGolemEntity::new, MobCategory.MISC).sized(0.75F, 1.0625F).eyeHeight(0.8F).clientTrackingRange(10).build(VersionedEntityTypeResourceId.create("tuff_golem")));
        WILDFIRE = ENTITY_TYPES.register("wildfire", () -> EntityType.Builder.of(WildfireEntity::new, MobCategory.MONSTER).sized(0.7F * WildfireEntity.SCALE, 1.875F * WildfireEntity.SCALE).clientTrackingRange(10).fireImmune().build(VersionedEntityTypeResourceId.create("wildfire")));

        PLAYER_ILLUSION = ENTITY_TYPES.register("player_illusion", () -> EntityType.Builder.of(PlayerIllusionEntity::new, MobCategory.MISC).sized(0.7F, 1.875F).clientTrackingRange(10).fireImmune().build(VersionedEntityTypeResourceId.create("player_illusion")));

        SharedConstants.CHECK_DATA_FIXER_SCHEMA = previousUseChoiceTypeRegistrations;
    }

    public static void registerEntityAttributes(RegisterEntityAttributesEvent event) {
        event.register(ReduxEntities.BARNACLE.get(), BarnacleEntity.createBarnacleAttributes());
        event.register(ReduxEntities.PENGUIN.get(), PenguinEntity.createPenguinAttributes());

        event.register(ReduxEntities.COPPER_GOLEM.get(), CopperGolemEntity.createCopperGolemAttributes());

        event.register(ReduxEntities.CRAB.get(), CrabEntity.createCrabAttributes());
        event.register(ReduxEntities.GLARE.get(), GlareEntity.createGlareAttributes());
        event.register(ReduxEntities.ICEOLOGER.get(), IceologerEntity.createIceologerAttributes());
        event.register(ReduxEntities.ILLUSIONER.get(), IllusionerEntity.createAttributes());
        event.register(ReduxEntities.MAULER.get(), MaulerEntity.createMaulerAttributes());
        event.register(ReduxEntities.RASCAL.get(), RascalEntity.createRascalAttributes());
        event.register(ReduxEntities.TUFF_GOLEM.get(), TuffGolemEntity.createTuffGolemAttributes());
        event.register(ReduxEntities.WILDFIRE.get(), WildfireEntity.createWildfireAttributes());

        event.register(ReduxEntities.PLAYER_ILLUSION.get(), PlayerIllusionEntity.createPlayerIllusionAttributes());

    }

    public static void registerEntitySpawnRestrictions(RegisterEntitySpawnRestrictionsEvent event) {
        event.register(BARNACLE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BarnacleEntity::canSpawn);
        event.register(PENGUIN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PenguinEntity::canSpawn);
        event.register(CRAB.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CrabEntity::canSpawn);
        event.register(GLARE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GlareEntity::canSpawn);
        event.register(ICEOLOGER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, IceologerEntity::checkPatrollingMonsterSpawnRules);
        event.register(ILLUSIONER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, IllusionerEntity::checkPatrollingMonsterSpawnRules);
        event.register(MAULER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MaulerEntity::canSpawn);
        event.register(RASCAL.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RascalEntity::canSpawn);
    }

    public static void addSpawnBiomeModifications(AddSpawnBiomeModificationsEvent event) {
        event.add(ReduxTags.Biomes.HAS_PENGUIN, MobCategory.CREATURE, PENGUIN.get(), 4, 4, 8);
        event.add(ReduxTags.Biomes.HAS_BARNACLE, MobCategory.MONSTER, BARNACLE.get(), 4, 1, 1);

        event.add(ReduxTags.Biomes.HAS_CRAB, MobCategory.CREATURE, CRAB.get(), 14, 2, 4);

        event.add(ReduxTags.Biomes.HAS_GLARE, CustomSpawnGroup.getGlaresCategory(), GLARE.get(), 4, 1, 1);

        event.add(ReduxTags.Biomes.HAS_BADLANDS_MAULER, MobCategory.CREATURE, MAULER.get(), 3, 1, 1);

        event.add(ReduxTags.Biomes.HAS_DESERT_MAULER, MobCategory.CREATURE, MAULER.get(), 2, 1, 1);

        event.add(ReduxTags.Biomes.HAS_SAVANNA_MAULER, MobCategory.CREATURE, MAULER.get(), 2, 1, 1);

        event.add(ReduxTags.Biomes.HAS_RASCAL, CustomSpawnGroup.getRascalsCategory(), RASCAL.get(), 1, 1, 1);
    }

    private ReduxEntities() {
    }

    private static <T extends Entity> EntityType<T> register(String path, EntityType.Builder<T> builder) {
        var id = MinecraftRedux.id(path);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, EntityTypeRegistration.build(builder, id.toString()));
    }

    public static void registerAdditionalAttributes() {
        FabricDefaultAttributeRegistry.register(HEROBRINE, Herobrine.createAttributes());
        FabricDefaultAttributeRegistry.register(ZOMBIE_NAUTILUS, ZombieNautilus.createAttributes());
        FabricDefaultAttributeRegistry.register(NAUTILUS, AbstractNautilus.createAttributes());
        FabricDefaultAttributeRegistry.register(ALLIGATOR, AlligatorEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(END_ENDERMAN, EndEnderman.createAttributes());
        FabricDefaultAttributeRegistry.register(END_ISLANDS_ENDERMAN, EndIslandsEnderman.createAttributes());
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(
                        Biomes.END_HIGHLANDS,
                        Biomes.END_MIDLANDS,
                        Biomes.SMALL_END_ISLANDS,
                        Biomes.END_BARRENS),
                MobCategory.MONSTER, END_ISLANDS_ENDERMAN, 5, 1, 1);
        FabricDefaultAttributeRegistry.register(OCEAN_CREEPER, BaseCreeper.createAttributes(OceanCreeper.OCEAN));
        FabricDefaultAttributeRegistry.register(BASS, Bass.createAttributes());
        FabricDefaultAttributeRegistry.register(CATFISH, Catfish.createAttributes());
        FabricDefaultAttributeRegistry.register(LIZARD, Lizard.createAttributes());
        FabricDefaultAttributeRegistry.register(VULTURE, Vulture.createAttributes());
    }
}
