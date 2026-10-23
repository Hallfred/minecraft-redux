package com.haugen.redux.worldgen;

import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.ArrayList;

/** One chunk-wide pass: coherent shrub swaths, grass clearings, and water-dependent woodland. */
public final class GrapevineVegetationFeature extends Feature<NoneFeatureConfiguration> {
	private final boolean shrublands;

	public GrapevineVegetationFeature(boolean shrublands) {
		super(NoneFeatureConfiguration.CODEC);
		this.shrublands = shrublands;
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		RandomSource random = context.random();
		int startX = context.origin().getX() & ~15;
		int startZ = context.origin().getZ() & ~15;
		var noise = new SimplexNoise(RandomSource.create(level.getSeed() ^ 0x475241504556494EL));
		boolean placed = false;

		// Trees go first so ground cover respects their trunks and canopies.
		for (int attempt = 0; attempt < 6; attempt++) {
			BlockPos pos = surface(level, startX + 2 + random.nextInt(12), startZ + 2 + random.nextInt(12));
			if (!belongsToBiome(level, pos) || !isSoil(level.getBlockState(pos.below())) || !level.isEmptyBlock(pos)) continue;
			boolean waterside = hasSurfaceWater(level, pos);
			if (!(waterside && random.nextBoolean()) && !(shrublands && random.nextInt(40) == 0)) continue;
			String tree = shrublands ? switch (random.nextInt(4)) {
				case 0 -> "minecraft-redux:olive_tree";
				case 1, 2 -> "minecraft-redux:cypress_tree";
				default -> "minecraft:pine";
			} : switch (random.nextInt(6)) {
				case 0 -> "minecraft-redux:olive_tree";
				case 1 -> "minecraft-redux:cypress_tree";
				case 2 -> "minecraft:birch";
				default -> "minecraft:oak";
			};
			var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
					.get(ResourceLocation.parse(tree));
			if (configured != null) placed |= configured.place(level, context.chunkGenerator(), random, pos);
		}

		// Shared dry clearings keep sand, rock outcrops, and cacti together.
		if (random.nextInt(shrublands ? 4 : 8) == 0) {
			BlockPos pos = surface(level, startX + 5 + random.nextInt(6), startZ + 5 + random.nextInt(6));
			if (belongsToBiome(level, pos) && isSoil(level.getBlockState(pos.below())) && level.isEmptyBlock(pos)) {
				placed |= placeDryPatch(level, pos, random);
			}
		}

		for (int x = startX; x < startX + 16; x++) {
			for (int z = startZ; z < startZ + 16; z++) {
				BlockPos pos = surface(level, x, z);
				if (!belongsToBiome(level, pos) || !level.isEmptyBlock(pos)) continue;
				if (!isSoil(level.getBlockState(pos.below()))) continue;
				double cover = shrubCover(noise, x, z);
				// Share the existing sparse flower slots among the new plants.
				if (random.nextInt(cover > 0 ? 90 : 160) == 0) {
					var plant = random.nextInt(3) == 0 ? ReduxBlocks.SAGE_SUCCULENT.get() : ReduxBlocks.LAVENDER.get();
					if (plant.defaultBlockState().canSurvive(level, pos)
							&& (!(plant instanceof DoublePlantBlock) || level.isEmptyBlock(pos.above()))) {
						if (plant instanceof DoublePlantBlock) DoublePlantBlock.placeAt(level, plant.defaultBlockState(), pos, 2);
						else level.setBlock(pos, plant.defaultBlockState(), 2);
						placed = true;
						continue;
					}
				}
				if (cover > (shrublands ? 0.03 : -0.08)) {
					if (random.nextInt(shrublands ? 18 : 10) == 0) {
						placed |= placeBush(level, pos);
					}
				} else if (random.nextFloat() < (shrublands ? 0.17F : 0.32F)
						&& level.isEmptyBlock(pos.above()) && ReduxBlocks.GOLDEN_GRASS.defaultBlockState().canSurvive(level, pos)) {
					DoublePlantBlock.placeAt(level, ReduxBlocks.GOLDEN_GRASS.defaultBlockState(), pos, 2);
					placed = true;
				}
			}
		}

		return placed;
	}

	private static double shrubCover(SimplexNoise noise, int x, int z) {
		return noise.getValue(x / 48.0, z / 48.0) + 0.22 * noise.getValue(x / 13.0, z / 13.0);
	}

	private boolean belongsToBiome(WorldGenLevel level, BlockPos pos) {
		return level.getBiome(pos).is(shrublands ? ReduxBiomes.GRAPEVINE_SHRUBLANDS : ReduxBiomes.GRAPEVINE_FIELDS);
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

	private static boolean placeBush(WorldGenLevel level, BlockPos pos) {
		// Check the whole footprint before writing, so shrubs never bury plants or perch on cliffs.
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos base = pos.offset(dx, 0, dz);
				if (!isSoil(level.getBlockState(base.below())) || !level.isEmptyBlock(base) || !level.isEmptyBlock(base.above())) return false;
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

	private static boolean clearForCactus(WorldGenLevel level, BlockPos pos) {
		if (!level.isEmptyBlock(pos)) return false;
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			if (!level.isEmptyBlock(pos.relative(direction))) return false;
		}
		return true;
	}

	private boolean placeDryPatch(WorldGenLevel level, BlockPos pos, RandomSource random) {
		var patch = new ArrayList<BlockPos>();
		int radiusX = 5 + random.nextInt(3);
		int radiusZ = 5 + random.nextInt(3);
		for (int dx = -radiusX; dx <= radiusX; dx++) {
			for (int dz = -radiusZ; dz <= radiusZ; dz++) {
				double distance = dx * dx / (double)(radiusX * radiusX) + dz * dz / (double)(radiusZ * radiusZ);
				if (distance > 1 || (distance > 0.7 && random.nextInt(3) == 0)) continue;
				BlockPos ground = surface(level, pos.getX() + dx, pos.getZ() + dz).below();
				// Follow gentle slopes without burying plants, replacing water, or leaving falling sand.
				if (Math.abs(ground.getY() - pos.getY() + 1) > 3 || !belongsToBiome(level, ground.above())
						|| !isSoil(level.getBlockState(ground)) || !level.isEmptyBlock(ground.above())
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
		placeBoulder(level, pos, random, patch.size() >= 65 ? 2 + random.nextInt(2) : 2);
		if (shrublands && patch.size() >= 80) {
			BlockPos second = pos.offset(random.nextBoolean() ? 2 : -2, 0, random.nextBoolean() ? 2 : -2);
			placeBoulder(level, second, random, 1);
		}
		int target = 2 + random.nextInt(3);
		for (int attempt = 0, cacti = 0; attempt < 32 && cacti < target; attempt++) {
			BlockPos base = patch.get(random.nextInt(patch.size())).above();
			if (!level.getBlockState(base.below()).is(Blocks.SAND) || !clearForCactus(level, base)) continue;
			int nearbySand = 0;
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (level.getBlockState(base.offset(dx, -1, dz)).is(Blocks.SAND)) nearbySand++;
				}
			}
			if (nearbySand < 5) continue;
			for (int y = 0, height = 1 + random.nextInt(3); y < height; y++) {
				BlockPos segment = base.above(y);
				if (!clearForCactus(level, segment) || !Blocks.CACTUS.defaultBlockState().canSurvive(level, segment)) break;
				level.setBlock(segment, Blocks.CACTUS.defaultBlockState(), 2);
			}
			cacti++;
		}
		return true;
	}

	private static void placeBoulder(WorldGenLevel level, BlockPos pos, RandomSource random, int radius) {
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -1; dy <= radius; dy++) {
					if (dx * dx + dz * dz + dy * dy > radius * radius + 1) continue;
					BlockPos rock = pos.offset(dx, dy, dz);
					BlockState existing = level.getBlockState(rock);
					if (existing.isAir() || isSoil(existing) || existing.is(Blocks.SAND) || existing.is(BlockTags.REPLACEABLE_BY_TREES)) {
						int palette = random.nextInt(20);
						var material = palette == 0 ? Blocks.TERRACOTTA : palette < 3 ? Blocks.SANDSTONE
								: palette < 7 ? Blocks.ANDESITE : Blocks.STONE;
						level.setBlock(rock, material.defaultBlockState(), 2);
					}
				}
			}
		}
	}
}
