// Adapted from VanillaBackport's DrownedMixin. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.content.ocean;

import com.haugen.redux.entity.nautilus.ZombieNautilus;

import com.haugen.redux.registry.ReduxEntities;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;

public final class ZombieNautilusSpawning {
    private ZombieNautilusSpawning() {
    }

    public static void trySpawnMount(Drowned drowned, ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason) {
        if ((reason != MobSpawnType.NATURAL && reason != MobSpawnType.STRUCTURE)
                || drowned.isBaby() || drowned.isPassenger() || !drowned.getMainHandItem().is(Items.TRIDENT)
                || level.getBiome(drowned.blockPosition()).is(BiomeTags.MORE_FREQUENT_DROWNED_SPAWNS)
                || level.getRandom().nextFloat() >= 0.5F) {
            return;
        }
        ZombieNautilus mount = ReduxEntities.ZOMBIE_NAUTILUS.create(drowned.level());
        if (mount == null) return;
        if (reason == MobSpawnType.STRUCTURE) mount.setPersistenceRequired();
        mount.moveTo(drowned.getX(), drowned.getY(), drowned.getZ(), drowned.getYRot(), 0.0F);
        mount.finalizeSpawn(level, difficulty, reason, null);
        if (drowned.startRiding(mount)) level.addFreshEntity(mount);
    }
}
