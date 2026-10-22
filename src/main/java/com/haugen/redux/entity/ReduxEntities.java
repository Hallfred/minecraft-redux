package com.haugen.redux.entity;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.base.WaterCreeper;
import com.haugen.redux.entity.custom.PufferfishCreeper;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Entity registration and natural spawning.
 * v0.6 adds the Creative spawn egg without altering entity behavior.
 */
public final class ReduxEntities {
    public static final EntityType<com.haugen.redux.nautilus.ZombieNautilus> ZOMBIE_NAUTILUS = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, MinecraftRedux.id("zombie_nautilus"),
            EntityType.Builder.of(com.haugen.redux.nautilus.ZombieNautilus::new, MobCategory.MONSTER)
                    .sized(0.875F, 0.95F).passengerAttachments(1.1375F).eyeHeight(0.2751F).clientTrackingRange(10)
                    .build(MinecraftRedux.id("zombie_nautilus").toString()));
    public static final EntityType<com.haugen.redux.nautilus.Nautilus> NAUTILUS = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, MinecraftRedux.id("nautilus"),
            FabricEntityType.Builder.createMob(com.haugen.redux.nautilus.Nautilus::new, MobCategory.WATER_CREATURE,
                    builder -> builder.spawnRestriction(SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            com.haugen.redux.nautilus.AbstractNautilus::checkNautilusSpawnRules))
                    .sized(0.875F, 0.95F).passengerAttachments(1.1375F).eyeHeight(0.2751F).clientTrackingRange(10)
                    .build(MinecraftRedux.id("nautilus").toString()));
    public static final EntityType<AlligatorEntity> ALLIGATOR = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            MinecraftRedux.id("alligator"),
            FabricEntityType.Builder.createMob(
                    AlligatorEntity::new,
                    MobCategory.CREATURE,
                    builder -> builder.spawnRestriction(
                            SpawnPlacementTypes.ON_GROUND,
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            AlligatorSpawning::canSpawnOnBank
                    )
            )
            .sized(1.4F, 0.9F)
            .build(MinecraftRedux.id("alligator").toString())
    );
    public static final EntityType<EndEnderman> END_ENDERMAN = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            MinecraftRedux.id("end_enderman"),
            FabricEntityType.Builder.createMob(
                    EndEnderman::new,
                    MobCategory.MONSTER,
                    builder -> builder.spawnRestriction(
                            SpawnPlacementTypes.ON_GROUND,
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            EndEnderman::checkMonsterSpawnRules
                    )
            )
            .sized(0.6f, 2.5f)
            .fireImmune()
            .eyeHeight(2.35f)
            .build(MinecraftRedux.id("end_enderman").toString())
    );
    public static final EntityType<PufferfishCreeper> OCEAN_CREEPER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            MinecraftRedux.id("ocean_creeper"),
            FabricEntityType.Builder.createMob(PufferfishCreeper.ofPufferfish(OceanCreeper.OCEAN),
                            MobCategory.MONSTER,
                            builder -> builder.spawnRestriction(
                                    SpawnPlacementTypes.IN_WATER,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                    WaterCreeper::checkWaterSpawnRules
                            )
                    )
                    .sized(0.7F, 1.7F)
                    .build(MinecraftRedux.id("ocean_creeper").toString())
    );

    private ReduxEntities() { }

    public static void register() {
        FabricDefaultAttributeRegistry.register(ZOMBIE_NAUTILUS, com.haugen.redux.nautilus.ZombieNautilus.createAttributes());
        FabricDefaultAttributeRegistry.register(NAUTILUS, com.haugen.redux.nautilus.AbstractNautilus.createAttributes());
        com.haugen.redux.nautilus.NautilusContent.register();
        FabricDefaultAttributeRegistry.register(ALLIGATOR, AlligatorEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(END_ENDERMAN, EndEnderman.createAttributes());
        FabricDefaultAttributeRegistry.register(OCEAN_CREEPER, com.haugen.redux.entity.base.BaseCreeper.createAttributes(OceanCreeper.OCEAN));
        OceanCreeperContent.register();
        AlligatorSpawning.registerBiomeSpawns();
        com.haugen.redux.item.AlligatorItems.register();
    }
}
