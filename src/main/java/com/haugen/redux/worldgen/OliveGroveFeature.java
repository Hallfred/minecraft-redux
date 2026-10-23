package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Small groves on dry soil, with a replaceable configured tree as the olive placeholder. */
public final class OliveGroveFeature extends Feature<NoneFeatureConfiguration> {
	private static final int[][] SITES = {{4, 4}, {10, 4}, {10, 10}, {4, 10}};

	public OliveGroveFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
		var level = context.level();
		var random = context.random();
		var tree = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
				.getHolderOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE,
						MinecraftRedux.id("olive_tree")));
		int startX = context.origin().getX() & ~15;
		int startZ = context.origin().getZ() & ~15;
		int target = 2 + random.nextInt(3);
		int first = random.nextInt(SITES.length);
		int placed = 0;
		for (int attempt = 0; attempt < SITES.length && placed < target; attempt++) {
			int[] site = SITES[(first + attempt) % SITES.length];
			int x = startX + site[0] + random.nextInt(3) - 1;
			int z = startZ + site[1] + random.nextInt(3) - 1;
			BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			var biome = level.getBiome(pos);
			var soil = level.getBlockState(pos.below());
			if ((!biome.is(ReduxBiomes.GRAPEVINE_FIELDS) && !biome.is(ReduxBiomes.GRAPEVINE_SHRUBLANDS))
					|| (!soil.is(Blocks.GRASS_BLOCK) && !soil.is(Blocks.DIRT) && !soil.is(Blocks.COARSE_DIRT))
					|| !level.isEmptyBlock(pos)) continue;
			if (tree.value().place(level, context.chunkGenerator(), random, pos)) placed++;
		}
		return placed > 0;
	}
}
