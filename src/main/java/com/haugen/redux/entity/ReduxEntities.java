package com.haugen.redux.entity;

import com.haugen.redux.MinecraftRedux;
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

    private ReduxEntities() { }

    /** Called once from MinecraftRedux.onInitialize(), as before. */
    public static void register() {
        FabricDefaultAttributeRegistry.register(ALLIGATOR, AlligatorEntity.createAttributes());
        AlligatorSpawning.registerBiomeSpawns();
        com.haugen.redux.item.AlligatorItems.register();
    }
}
