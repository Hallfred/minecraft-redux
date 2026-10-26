package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.ocean.AlligatorSpawning;
import com.haugen.redux.entity.*;
import com.haugen.redux.entity.base.BaseCreeper;
import com.haugen.redux.entity.base.WaterCreeper;
import com.haugen.redux.entity.custom.PufferfishCreeper;
import com.haugen.redux.entity.nautilus.AbstractNautilus;
import com.haugen.redux.entity.nautilus.Nautilus;
import com.haugen.redux.entity.nautilus.ZombieNautilus;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Shared entity types and default attributes. Feature content is initialized by MinecraftRedux.
 */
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
    public static final EntityType<PufferfishCreeper> OCEAN_CREEPER = register("ocean_creeper",
            FabricEntityType.Builder.createMob(PufferfishCreeper.ofPufferfish(OceanCreeper.OCEAN),
                            MobCategory.MONSTER,
                            builder -> builder.spawnRestriction(SpawnPlacementTypes.IN_WATER,
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WaterCreeper::checkWaterSpawnRules))
                    .sized(0.7F, 1.7F));
    public static final EntityType<Bass> BASS = register("bass", EntityType.Builder.of(Bass::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.4F).clientTrackingRange(4));
    public static final EntityType<Catfish> CATFISH = register("catfish", EntityType.Builder.of(Catfish::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.4F).clientTrackingRange(4));
    public static final EntityType<Lizard> LIZARD = register("lizard", EntityType.Builder.of(Lizard::new, MobCategory.CREATURE).sized(0.8F, 0.5F).clientTrackingRange(10));
    public static final EntityType<LizardTail> LIZARD_TAIL = register("lizard_tail", EntityType.Builder.of(LizardTail::new, MobCategory.CREATURE).sized(0.7F, 0.5F).clientTrackingRange(10));
    public static final EntityType<Tortoise> TORTOISE = register("tortoise", EntityType.Builder.of(Tortoise::new, MobCategory.CREATURE).sized(1.2F, 0.875F).clientTrackingRange(10));
    public static final EntityType<Vulture> VULTURE = register("vulture", EntityType.Builder.of(Vulture::new, MobCategory.CREATURE).sized(0.9F, 0.5F).clientTrackingRange(10));

    private ReduxEntities() {
    }

    private static <T extends Entity> EntityType<T> register(String path, EntityType.Builder<T> builder) {
        var id = MinecraftRedux.id(path);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(id.toString()));
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(HEROBRINE, Herobrine.createAttributes());
        FabricDefaultAttributeRegistry.register(ZOMBIE_NAUTILUS, ZombieNautilus.createAttributes());
        FabricDefaultAttributeRegistry.register(NAUTILUS, AbstractNautilus.createAttributes());
        FabricDefaultAttributeRegistry.register(ALLIGATOR, AlligatorEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(END_ENDERMAN, EndEnderman.createAttributes());
        FabricDefaultAttributeRegistry.register(OCEAN_CREEPER, BaseCreeper.createAttributes(OceanCreeper.OCEAN));
        FabricDefaultAttributeRegistry.register(BASS, Bass.createAttributes());
        FabricDefaultAttributeRegistry.register(CATFISH, Catfish.createAttributes());
        FabricDefaultAttributeRegistry.register(LIZARD, Lizard.createAttributes());
        FabricDefaultAttributeRegistry.register(LIZARD_TAIL, LizardTail.createAttributes());
        FabricDefaultAttributeRegistry.register(TORTOISE, Tortoise.createAttributes());
        FabricDefaultAttributeRegistry.register(VULTURE, Vulture.createAttributes());
    }
}
