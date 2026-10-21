package com.haugen.redux.entity;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Entity registration and natural spawning.
 * v0.6 adds the Creative spawn egg without altering entity behavior.
 */
public final class ReduxEntities {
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

    private ReduxEntities() { }

    public static void register() {
        FabricDefaultAttributeRegistry.register(ALLIGATOR, AlligatorEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(END_ENDERMAN, EndEnderman.createAttributes());
        AlligatorSpawning.registerBiomeSpawns();
        com.haugen.redux.item.AlligatorItems.register();
    }
}
