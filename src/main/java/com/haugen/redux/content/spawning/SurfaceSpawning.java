// SPDX-License-Identifier: CC-BY-NC-SA-4.0
package com.haugen.redux.content.spawning;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Matcha's surface restrictions, applied before a spawn is created rather than killing it. */
public final class SurfaceSpawning {
    public static final TagKey<EntityType<?>> SURFACE_HOSTILES = TagKey.create(Registries.ENTITY_TYPE,
            MinecraftRedux.id("surface_hostiles"));
    public static final TagKey<Structure> DUNGEONS = TagKey.create(Registries.STRUCTURE,
            MinecraftRedux.id("surface_spawn_dungeons"));

    public static boolean allows(EntityType<?> type, ServerLevelAccessor accessor, MobSpawnType reason, BlockPos pos) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION
                && reason != MobSpawnType.PATROL && reason != MobSpawnType.REINFORCEMENT) return true;
        ServerLevel level = accessor.getLevel();
        if (level.dimension() != Level.OVERWORLD || type.getCategory() != MobCategory.MONSTER) return true;
        // Hunters use their own forest surface checks, independent of the hostile progression gate.
        if (type == ReduxEntities.ILLAGER_HUNTER.get()) return true;
        boolean safe = isSurfaceSafe(level);
        if (!safe && type.is(SURFACE_HOSTILES)) return true;
        // Sky exposure includes open ravines below sea level. Water must not shelter drowned.
        if (level.canSeeSkyFromBelowWater(pos)) return false;
        if (pos.getY() < level.getSeaLevel()) return true;
        // Only an enclosed dungeon is exempt; surface roofs and tree cover are not.
        return level.structureManager().getStructureWithPieceAt(pos, DUNGEONS).isValid();
    }

    public static boolean isSurfaceSafe(ServerLevel level) {
        ServerLevel end = level.getServer().getLevel(Level.END);
        var fight = end == null ? null : end.getDragonFight();
        // Vanilla persists this flag through restarts and keeps it true during dragon respawns.
        return fight != null && fight.hasPreviouslyKilledDragon();
    }

    private SurfaceSpawning() {}
}
