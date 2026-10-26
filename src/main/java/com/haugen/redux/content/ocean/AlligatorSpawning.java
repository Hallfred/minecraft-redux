package com.haugen.redux.content.ocean;

import com.haugen.redux.entity.AlligatorEntity;
import com.haugen.redux.registry.ReduxEntities;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Natural placement rules for the Redux alligator.
 * Spawns only on dirt-like, sandy, or muddy dry shores near exposed water.
 * The biome weights are relative weights among the CREATURE spawn entries;
 * they are not probabilities per tick or per chunk.
 */
public final class AlligatorSpawning {
    public static final int SWAMP_WEIGHT = 8;
    public static final int RIVER_WEIGHT = 2;
    public static final int WATER_SEARCH_RADIUS = 5;

    private AlligatorSpawning() {
    }

    public static void registerBiomeSpawns() {
        // Only the temperate river, not the frozen river.
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)
                        .or(BiomeSelectors.tag(com.haugen.redux.registry.ReduxTags.Biomes.HAS_ALLIGATOR))
                        .and(context -> !context.hasTag(com.haugen.redux.registry.ReduxTags.Biomes.BLACKLIST_ALLIGATOR)),
                MobCategory.CREATURE, ReduxEntities.ALLIGATOR,
                SWAMP_WEIGHT, 1, 2
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(Biomes.RIVER)
                        .and(context -> !context.hasTag(com.haugen.redux.registry.ReduxTags.Biomes.BLACKLIST_ALLIGATOR)),
                MobCategory.CREATURE, ReduxEntities.ALLIGATOR,
                RIVER_WEIGHT, 1, 2
        );
    }

    /**
     * Spawn predicate used only by natural/chunk-generation spawning.
     */
    public static boolean canSpawnOnBank(EntityType<AlligatorEntity> type,
                                         ServerLevelAccessor level,
                                         MobSpawnType reason,
                                         BlockPos feet,
                                         RandomSource random) {
        if (!Mob.checkMobSpawnRules(type, level, reason, feet, random)) {
            return false;
        }

        // Require a solid shore beneath the mob and no water at its feet.
        BlockState ground = level.getBlockState(feet.below());
        boolean validBank = ground.is(BlockTags.DIRT)
                || ground.is(BlockTags.SAND)
                || ground.is(Blocks.MUD);
        if (!validBank || !level.getFluidState(feet).isEmpty()) {
            return false;
        }

        // Prevent animals spawning inside solid blocks. Non-solid grasses are fine.
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
            return false;
        }

        return hasNearbySurfaceWater(level, feet);
    }

    /**
     * Search a radius of five blocks horizontally and up to two blocks below
     * spawn-feet height, so banks one or two blocks above water still work.
     * The water must have a non-fluid block above it (or a lily pad):
     * exposed shoreline water, not an enclosed or entirely submerged pocket.
     */
    private static boolean hasNearbySurfaceWater(ServerLevelAccessor level, BlockPos feet) {
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        int r = WATER_SEARCH_RADIUS;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                for (int dy = -2; dy <= 0; dy++) {
                    sample.set(feet.getX() + dx, feet.getY() + dy, feet.getZ() + dz);
                    // Waterlogged vegetation (e.g. seagrass) counts, but waterlogged
                    // solid roots or blocks do not count as open swimming water.
                    if (!level.getFluidState(sample).is(FluidTags.WATER)
                            || !level.getBlockState(sample).getCollisionShape(level, sample).isEmpty()) {
                        continue;
                    }
                    above.set(sample.getX(), sample.getY() + 1, sample.getZ());
                    // Lily pads are a normal swamp surface; they should not
                    // disqualify otherwise accessible water beside a bank.
                    boolean exposedAbove = level.getFluidState(above).isEmpty()
                            && (level.getBlockState(above).getCollisionShape(level, above).isEmpty()
                            || level.getBlockState(above).is(Blocks.LILY_PAD));
                    if (exposedAbove) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
