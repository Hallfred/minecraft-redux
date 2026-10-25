package com.haugen.redux.entity.event;

import com.haugen.redux.compat.version.VersionedEntitySpawnReason;
import com.haugen.redux.event.entity.EntitySpawnEvent;
import com.haugen.redux.mixin.mobs.MobAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;

public final class OnEntitySpawn {
    public static boolean handleOnEntitySpawn(
            EntitySpawnEvent event,
            EntityType<? extends Mob> entityTypeToReplace,
            EntityType<? extends Mob> entityTypeToSpawn,
            boolean spawnCondition
    ) {
        Mob entity = event.entity();

        if (event.spawnReason() == VersionedEntitySpawnReason.NATURAL
                || event.spawnReason() == VersionedEntitySpawnReason.CHUNK_GENERATION
                || event.spawnReason() == VersionedEntitySpawnReason.STRUCTURE
                || event.spawnReason() == VersionedEntitySpawnReason.COMMAND
                || event.spawnReason() == VersionedEntitySpawnReason.MOB_SUMMONED
        ) {
            if (entity.getType() != entityTypeToReplace) {
                return false;
            }

            if (!spawnCondition) {
                return false;
            }

            LevelAccessor world = event.worldAccess();
            Mob entityToSpawn = entityTypeToSpawn.create(entity.level());

            if (entityToSpawn == null) {
                return false;
            }

            entityToSpawn

                    .moveTo(

                            entity.getX(),
                            entity.getY(),
                            entity.getZ(),
                            entityToSpawn.getRandom().nextFloat() * 360.0F,
                            0.0F
                    );

            entityToSpawn.copyPosition(entity);
            entityToSpawn.yBodyRotO = entity.yBodyRotO;
            entityToSpawn.yBodyRot = entity.yBodyRot;
            entityToSpawn.yHeadRotO = entity.yHeadRotO;
            entityToSpawn.yHeadRot = entity.yHeadRot;
            entityToSpawn.setBaby(entity.isBaby());
            entityToSpawn.setNoAi(entity.isNoAi());
            entityToSpawn.setInvulnerable(entity.isInvulnerable());

            if (entity.hasCustomName()) {
                entityToSpawn.setCustomName(entity.getCustomName());
                entityToSpawn.setCustomNameVisible(entity.isCustomNameVisible());
            }

            if (entity.isPersistenceRequired()) {
                entityToSpawn.setPersistenceRequired();
            }

            entityToSpawn.setCanPickUpLoot(entity.canPickUpLoot());

            for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
                ItemStack itemStack = entity.getItemBySlot(equipmentSlot);
                if (!itemStack.isEmpty()) {
                    entityToSpawn.setItemSlot(equipmentSlot, itemStack.copyAndClear());
                    float dropChance;

                    dropChance = ((MobAccessor) entity).friendsandfoes$getEquipmentDropChance(equipmentSlot);

                    entityToSpawn.setDropChance(equipmentSlot, dropChance);
                }
            }

            entityToSpawn.finalizeSpawn(
                    (ServerLevelAccessor) world,
                    world.getCurrentDifficultyAt(entity.blockPosition()),
                    event.spawnReason(),
                    null
            );

            boolean spawnResult = world.addFreshEntity(entityToSpawn);

            if (!spawnResult) {
                entity.discard();
                return false;
            }

            return true;
        }

        return false;
    }
}
