package com.haugen.redux.entity;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ReduxEntities {
    public static final EntityType<AlligatorEntity> ALLIGATOR = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            MinecraftRedux.id("alligator"),
            EntityType.Builder.of(AlligatorEntity::new, MobCategory.CREATURE)
                    .sized(1.4f, 0.9f)
                    .build(MinecraftRedux.id("alligator").toString())
    );

    private ReduxEntities() { }

    public static void register() {
        FabricDefaultAttributeRegistry.register(ALLIGATOR, AlligatorEntity.createAttributes());
    }
}
