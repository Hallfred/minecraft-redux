package com.haugen.redux.worldgen;

import com.haugen.redux.content.plant.BiomePlants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.ArrayList;

/** Independent plants, shrubs, and dry-clearing details sharing a world-coordinate cover field. */
public final class ShrublandFeatures {
    static boolean place(FeaturePlaceContext<LandscapeFeature.Config> context, java.util.function.Predicate<BlockPos> allowed) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int startX = context.origin().getX() & ~15, startZ = context.origin().getZ() & ~15;
        var component = context.config().component();
        var noise = new SimplexNoise(RandomSource.create(level.getSeed() ^ 0x475241504556494EL));
        boolean placed = false;
        if (component == LandscapeFeature.Component.WATERSIDE_TREES) {
            for (int attempt = 0; attempt < 6; attempt++) {
                BlockPos pos = surface(level, startX + 2 + random.nextInt(12), startZ + 2 + random.nextInt(12));
                if (!allowed.test(pos) || StructureClearance.blocksTreeOrigin(level, pos) || !isSoil(level.getBlockState(pos.below())) || !level.isEmptyBlock(pos)) continue;
                if (!hasSurfaceWater(level, pos) || !random.nextBoolean()) continue;
                String tree = switch (random.nextInt(6)) {
                    case 0, 1 -> "minecraft-redux:cypress_tree";
                    case 2 -> "minecraft:birch";
                    default -> "minecraft:oak";
                };
                var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.parse(tree));
                if (configured != null) placed |= configured.place(level, context.chunkGenerator(), random, pos);
            }
            return placed;
        }
        if (component == LandscapeFeature.Component.DRY_CLEARINGS) {
            if (random.nextInt(8) != 0) return false;
            BlockPos pos = surface(level, startX + 5 + random.nextInt(6), startZ + 5 + random.nextInt(6));
            return allowed.test(pos) && !StructureClearance.blocksOrigin(level, pos) && isSoil(level.getBlockState(pos.below()))
                    && level.isEmptyBlock(pos) && placeDryPatch(level, pos, random, allowed);
        }
        if (component == LandscapeFeature.Component.CLEARING_BOULDERS) {
            BlockPos best = null;
            int mostSand = 7;
            for (int x = startX; x < startX + 16; x++) for (int z = startZ; z < startZ + 16; z++) {
                BlockPos pos = surface(level, x, z);
                if (!allowed.test(pos) || StructureClearance.blocksOrigin(level, pos) || !level.isEmptyBlock(pos)
                        || !level.getBlockState(pos.below()).is(Blocks.SAND)) continue;
                int sand = sandCount(level, pos);
                if (sand > mostSand) { best = pos; mostSand = sand; }
            }
            if (best == null) return false;
            placeBoulder(level, best, random, 2, allowed);
            return true;
        }
        for (int x = startX; x < startX + 16; x++) for (int z = startZ; z < startZ + 16; z++) {
            BlockPos pos = surface(level, x, z);
            if (!allowed.test(pos) || StructureClearance.blocksOrigin(level, pos) || !level.isEmptyBlock(pos) || !isSoil(level.getBlockState(pos.below()))) continue;
            double cover = shrubCover(noise, x, z);
            switch (component) {
                case SHRUB_LAVENDER -> {
                    if (random.nextInt(cover > 0 ? 90 : 160) == 0 && random.nextInt(3) != 0 && BiomePlants.LAVENDER.defaultBlockState().canSurvive(level, pos)) {
                        level.setBlock(pos, BiomePlants.LAVENDER.defaultBlockState(), 2); placed = true;
                    }
                }
                case SHRUB_SWATHS -> { if (cover > -0.08 && random.nextInt(10) == 0) placed |= placeBush(level, pos, allowed); }
                case CLEARING_GOLDEN_GRASS -> {
                    if (cover <= -0.08 && random.nextFloat() < 0.32F && BiomePlants.GOLDEN_GRASS.defaultBlockState().canSurvive(level, pos)) {
                        level.setBlock(pos, BiomePlants.GOLDEN_GRASS.defaultBlockState(), 2); placed = true;
                    }
                }
                default -> throw new IllegalStateException("Not a shrubland component: " + component);
            }
        }
        return placed;
    }

    private static int sandCount(WorldGenLevel level, BlockPos pos) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            if (level.getBlockState(pos.offset(dx, -1, dz)).is(Blocks.SAND)) count++;
        return count;
    }

	private static double shrubCover(SimplexNoise noise, int x, int z) {
		return noise.getValue(x / 48.0, z / 48.0) + 0.22 * noise.getValue(x / 13.0, z / 13.0);
	}

	private static BlockPos surface(WorldGenLevel level, int x, int z) {
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}

	private static boolean isSoil(BlockState state) {
		return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT);
	}

	public static boolean hasSurfaceWater(WorldGenLevel level, BlockPos pos) {
		for (int dx = -10; dx <= 10; dx++) {
			for (int dz = -10; dz <= 10; dz++) {
				if (dx * dx + dz * dz > 100) continue;
				BlockPos top = surface(level, pos.getX() + dx, pos.getZ() + dz).below();
				if (Math.abs(top.getY() - pos.getY()) <= 4 && level.isWaterAt(top) && level.isEmptyBlock(top.above())) return true;
			}
		}
		return false;
	}

	private static boolean placeBush(WorldGenLevel level, BlockPos pos, java.util.function.Predicate<BlockPos> allowed) {
		// Check the whole footprint before writing, so shrubs never bury plants or perch on cliffs.
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos base = pos.offset(dx, 0, dz);
				if (!allowed.test(base) || StructureClearance.blocksTreeOrigin(level, base) || !isSoil(level.getBlockState(base.below())) || !level.isEmptyBlock(base) || !level.isEmptyBlock(base.above())) return false;
				for (Direction direction : Direction.Plane.HORIZONTAL) {
					if (level.getBlockState(base.relative(direction)).is(Blocks.CACTUS)
							|| level.getBlockState(base.above().relative(direction)).is(Blocks.CACTUS)) return false;
				}
			}
		}
		level.setBlock(pos, Blocks.OAK_LOG.defaultBlockState(), 2);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx != 0 || dz != 0) level.setBlock(pos.offset(dx, 0, dz),
						Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, Math.abs(dx) + Math.abs(dz)), 2);
				if (Math.abs(dx) + Math.abs(dz) <= 1) level.setBlock(pos.offset(dx, 1, dz),
						Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1 + Math.abs(dx) + Math.abs(dz)), 2);
			}
		}
		return true;
	}


	private static boolean placeDryPatch(WorldGenLevel level, BlockPos pos, RandomSource random, java.util.function.Predicate<BlockPos> allowed) {
		var patch = new ArrayList<BlockPos>();
		int radiusX = 5 + random.nextInt(3);
		int radiusZ = 5 + random.nextInt(3);
		for (int dx = -radiusX; dx <= radiusX; dx++) {
			for (int dz = -radiusZ; dz <= radiusZ; dz++) {
				double distance = dx * dx / (double)(radiusX * radiusX) + dz * dz / (double)(radiusZ * radiusZ);
				if (distance > 1 || (distance > 0.7 && random.nextInt(3) == 0)) continue;
				BlockPos ground = surface(level, pos.getX() + dx, pos.getZ() + dz).below();
				// Follow gentle slopes without burying plants, replacing water, or leaving falling sand.
				if (Math.abs(ground.getY() - pos.getY() + 1) > 3 || !allowed.test(ground.above())
						|| StructureClearance.blocksOrigin(level, ground.above()) || !isSoil(level.getBlockState(ground)) || !level.isEmptyBlock(ground.above())
						|| !level.getBlockState(ground.below()).isFaceSturdy(level, ground.below(), Direction.UP)) continue;
				patch.add(ground);
			}
		}
		// Reject cramped sites instead of scattering isolated sand or rock blocks.
		if (patch.size() < 32 || !patch.contains(pos.below())) return false;
		var accents = new SimplexNoise(RandomSource.create(level.getSeed() ^ 0x5445525241434F54L));
		for (BlockPos ground : patch) {
			double accent = accents.getValue(ground.getX() / 5.0, ground.getZ() / 5.0);
			// Small warm-colored pockets leave most of each clearing sandy and suitable for cacti.
			var material = accent > 0.65 ? Blocks.TERRACOTTA : accent < -0.65 ? Blocks.SANDSTONE : Blocks.SAND;
			level.setBlock(ground, material.defaultBlockState(), 2);
			// A shallow sandstone bed gives occasional exposed edges beneath the sand.
			if (accent < -0.45 && isSoil(level.getBlockState(ground.below()))) {
				level.setBlock(ground.below(), Blocks.SANDSTONE.defaultBlockState(), 2);
			}
		}

		return true;
	}

	private static void placeBoulder(WorldGenLevel level, BlockPos pos, RandomSource random, int radius, java.util.function.Predicate<BlockPos> allowed) {
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -1; dy <= radius; dy++) {
					if (dx * dx + dz * dz + dy * dy > radius * radius + 1) continue;
					BlockPos rock = pos.offset(dx, dy, dz);
					if (!allowed.test(rock) || StructureClearance.blocksOrigin(level, rock)) continue;
					BlockState existing = level.getBlockState(rock);
					if (existing.isAir() || isSoil(existing) || existing.is(Blocks.SAND) || existing.is(BlockTags.REPLACEABLE_BY_TREES)) {
						int palette = random.nextInt(20);
						var material = palette == 0 ? Blocks.TERRACOTTA : palette < 3 ? Blocks.SANDSTONE : Blocks.STONE;
						level.setBlock(rock, material.defaultBlockState(), 2);
					}
				}
			}
		}
	}
}
