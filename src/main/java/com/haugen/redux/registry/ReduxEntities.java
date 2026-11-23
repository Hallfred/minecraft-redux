package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.compat.platform.CustomSpawnGroup;
import com.haugen.redux.content.ocean.AlligatorSpawning;
import com.haugen.redux.entity.*;
import com.haugen.redux.entity.nautilus.AbstractNautilus;
import com.haugen.redux.entity.nautilus.Nautilus;
import com.haugen.redux.entity.nautilus.ZombieNautilus;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.tags.BiomeTags;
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
    public static final EntityType<Bass> BASS = register("bass", EntityType.Builder.of(Bass::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.4F).clientTrackingRange(4));
    public static final EntityType<Catfish> CATFISH = register("catfish", EntityType.Builder.of(Catfish::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.4F).clientTrackingRange(4));
    public static final EntityType<Lizard> LIZARD = register("lizard", EntityType.Builder.of(Lizard::new, MobCategory.CREATURE).sized(0.8F, 0.5F).clientTrackingRange(10));
    public static final EntityType<Vulture> VULTURE = register("vulture", EntityType.Builder.of(Vulture::new, MobCategory.CREATURE).sized(0.9F, 0.5F).clientTrackingRange(10));
    public static final EntityType<BrownBear> BROWN_BEAR = register("brown_bear",
            FabricEntityType.Builder.createMob(BrownBear::new, MobCategory.CREATURE,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.ON_GROUND,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules))
                    .sized(1.3F, 1.25F).clientTrackingRange(10));
    public static final EntityType<Muskox> MUSKOX = register("muskox",
            FabricEntityType.Builder.createMob(Muskox::new, MobCategory.CREATURE,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.ON_GROUND,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules))
                    .sized(0.9F, 1.4F).clientTrackingRange(10));
    public static final EntityType<Drenched> DRENCHED = register("drenched",
            FabricEntityType.Builder.createMob(Drenched::new, MobCategory.MONSTER,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.IN_WATER,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Drenched::checkSpawnRules))
                    .sized(0.6F, 1.95F).eyeHeight(1.74F).clientTrackingRange(8));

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

    static {
        BARNACLE = ENTITY_TYPES.register("barnacle", () -> EntityTypeRegistration.build(EntityType.Builder.of(BarnacleEntity::new, MobCategory.MONSTER).sized(1.353F * BarnacleEntity.SCALE, 0.6F * BarnacleEntity.SCALE).eyeHeight(0.75F).clientTrackingRange(10), "barnacle"));
        PENGUIN = ENTITY_TYPES.register("penguin", () -> EntityTypeRegistration.build(EntityType.Builder.of(PenguinEntity::new, MobCategory.CREATURE).sized(0.875F, 1.1875F).clientTrackingRange(10), "penguin"));

        COPPER_GOLEM = ENTITY_TYPES.register("copper_golem", () -> EntityTypeRegistration.build(EntityType.Builder.of(CopperGolemEntity::new, MobCategory.MISC).sized(0.75F, 1.375F).eyeHeight(0.75F).clientTrackingRange(10), "copper_golem"));

        CRAB = ENTITY_TYPES.register("crab", () -> EntityTypeRegistration.build(EntityType.Builder.of(CrabEntity::new, MobCategory.CREATURE).sized(0.875F, 0.5625F).clientTrackingRange(10), "crab"));
        GLARE = ENTITY_TYPES.register("glare", () -> EntityTypeRegistration.build(EntityType.Builder.of(GlareEntity::new, CustomSpawnGroup.getGlaresCategory()).sized(0.875F, 1.1875F).clientTrackingRange(8).updateInterval(2), "glare"));
        ICEOLOGER = ENTITY_TYPES.register("iceologer", () -> EntityTypeRegistration.build(EntityType.Builder.of(IceologerEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).passengerAttachments(2.0F).ridingOffset(-0.6F).clientTrackingRange(10), "iceologer"));
        ILLUSIONER = ENTITY_TYPES.register("illusioner", () -> EntityTypeRegistration.build(EntityType.Builder.of(IllusionerEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).passengerAttachments(2.0F).ridingOffset(-0.6F).clientTrackingRange(8), "illusioner"));
        ICE_CHUNK = ENTITY_TYPES.register("ice_chunk", () -> EntityTypeRegistration.build(EntityType.Builder.of(IceologerIceChunkEntity::new, MobCategory.MISC).fireImmune().sized(2.5F, 1.0F).clientTrackingRange(6), "ice_chunk"));
        MAULER = ENTITY_TYPES.register("mauler", () -> EntityTypeRegistration.build(EntityType.Builder.of(MaulerEntity::new, MobCategory.CREATURE).sized(0.5625F, 0.5625F).clientTrackingRange(10), "mauler"));
        RASCAL = ENTITY_TYPES.register("rascal", () -> EntityTypeRegistration.build(EntityType.Builder.of(RascalEntity::new, CustomSpawnGroup.getRascalsCategory()).sized(0.9F, 1.25F).clientTrackingRange(10).canSpawnFarFromPlayer(), "rascal"));
        TUFF_GOLEM = ENTITY_TYPES.register("tuff_golem", () -> EntityTypeRegistration.build(EntityType.Builder.of(TuffGolemEntity::new, MobCategory.MISC).sized(0.75F, 1.0625F).eyeHeight(0.8F).clientTrackingRange(10), "tuff_golem"));
        WILDFIRE = ENTITY_TYPES.register("wildfire", () -> EntityTypeRegistration.build(EntityType.Builder.of(WildfireEntity::new, MobCategory.MONSTER).sized(0.7F * WildfireEntity.SCALE, 1.875F * WildfireEntity.SCALE).clientTrackingRange(10).fireImmune(), "wildfire"));

        PLAYER_ILLUSION = ENTITY_TYPES.register("player_illusion", () -> EntityTypeRegistration.build(EntityType.Builder.of(PlayerIllusionEntity::new, MobCategory.MISC).sized(0.7F, 1.875F).clientTrackingRange(10).fireImmune(), "player_illusion"));

    }

    public static void registerEntityAttributes() {
        FabricDefaultAttributeRegistry.register(BARNACLE.get(), BarnacleEntity.createBarnacleAttributes());
        FabricDefaultAttributeRegistry.register(PENGUIN.get(), PenguinEntity.createPenguinAttributes());

        FabricDefaultAttributeRegistry.register(COPPER_GOLEM.get(), CopperGolemEntity.createCopperGolemAttributes());

        FabricDefaultAttributeRegistry.register(CRAB.get(), CrabEntity.createCrabAttributes());
        FabricDefaultAttributeRegistry.register(GLARE.get(), GlareEntity.createGlareAttributes());
        FabricDefaultAttributeRegistry.register(ICEOLOGER.get(), IceologerEntity.createIceologerAttributes());
        FabricDefaultAttributeRegistry.register(ILLUSIONER.get(), IllusionerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(MAULER.get(), MaulerEntity.createMaulerAttributes());
        FabricDefaultAttributeRegistry.register(RASCAL.get(), RascalEntity.createRascalAttributes());
        FabricDefaultAttributeRegistry.register(TUFF_GOLEM.get(), TuffGolemEntity.createTuffGolemAttributes());
        FabricDefaultAttributeRegistry.register(WILDFIRE.get(), WildfireEntity.createWildfireAttributes());

        FabricDefaultAttributeRegistry.register(PLAYER_ILLUSION.get(), PlayerIllusionEntity.createPlayerIllusionAttributes());

    }

    public static void registerEntitySpawnRestrictions() {
        SpawnPlacements.register(BARNACLE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BarnacleEntity::canSpawn);
        SpawnPlacements.register(PENGUIN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PenguinEntity::canSpawn);
        SpawnPlacements.register(CRAB.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CrabEntity::canSpawn);
        SpawnPlacements.register(GLARE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GlareEntity::canSpawn);
        SpawnPlacements.register(ICEOLOGER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, IceologerEntity::checkPatrollingMonsterSpawnRules);
        SpawnPlacements.register(ILLUSIONER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, IllusionerEntity::checkPatrollingMonsterSpawnRules);
        SpawnPlacements.register(MAULER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MaulerEntity::canSpawn);
        SpawnPlacements.register(RASCAL.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RascalEntity::canSpawn);
    }

    public static void addSpawnBiomeModifications() {
        addSpawn(ReduxTags.Biomes.HAS_PENGUIN, MobCategory.CREATURE, PENGUIN.get(), 4, 4, 8);
        addSpawn(ReduxTags.Biomes.HAS_BROWN_BEAR, MobCategory.CREATURE, BROWN_BEAR, 2, 1, 1);
        addSpawn(ReduxTags.Biomes.HAS_MUSKOX, MobCategory.CREATURE, MUSKOX, 5, 2, 4);
        addSpawn(ReduxTags.Biomes.HAS_DRENCHED, MobCategory.MONSTER, DRENCHED, 8, 1, 2);
        addSpawn(ReduxTags.Biomes.HAS_BARNACLE, MobCategory.MONSTER, BARNACLE.get(), 4, 1, 1);

        addSpawn(ReduxTags.Biomes.HAS_CRAB, MobCategory.CREATURE, CRAB.get(), 14, 2, 4);

        addSpawn(ReduxTags.Biomes.HAS_GLARE, CustomSpawnGroup.getGlaresCategory(), GLARE.get(), 4, 1, 1);

        addSpawn(ReduxTags.Biomes.HAS_BADLANDS_MAULER, MobCategory.CREATURE, MAULER.get(), 3, 1, 1);

        addSpawn(ReduxTags.Biomes.HAS_DESERT_MAULER, MobCategory.CREATURE, MAULER.get(), 2, 1, 1);

        addSpawn(ReduxTags.Biomes.HAS_SAVANNA_MAULER, MobCategory.CREATURE, MAULER.get(), 2, 1, 1);

        addSpawn(ReduxTags.Biomes.HAS_RASCAL, CustomSpawnGroup.getRascalsCategory(), RASCAL.get(), 1, 1, 1);
    }

    private static void addSpawn(net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> tag,
                                 MobCategory category, EntityType<?> type, int weight, int min, int max) {
        BiomeModifications.addSpawn(
                selector -> selector.hasTag(tag) && selector.hasTag(BiomeTags.IS_OVERWORLD),
                category, type, weight, min, max);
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
        FabricDefaultAttributeRegistry.register(BASS, Bass.createAttributes());
        FabricDefaultAttributeRegistry.register(CATFISH, Catfish.createAttributes());
        FabricDefaultAttributeRegistry.register(LIZARD, Lizard.createAttributes());
        FabricDefaultAttributeRegistry.register(VULTURE, Vulture.createAttributes());
        FabricDefaultAttributeRegistry.register(BROWN_BEAR, BrownBear.createAttributes());
        FabricDefaultAttributeRegistry.register(MUSKOX, Cow.createAttributes());
        FabricDefaultAttributeRegistry.register(DRENCHED, Drowned.createAttributes());
    }
}
