package com.haugen.redux.worldgen;

import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Occasional clusters of tapered, weathered stone stacks, with biome-local rock palettes. */
public final class StonePillarFeature extends Feature<NoneFeatureConfiguration> {
    public StonePillarFeature() { super(NoneFeatureConfiguration.CODEC); }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level(); var random = context.random();
        var noise = new LandscapeNoise(level.getSeed());
        boolean placed = false;
        int count = 1 + random.nextInt(3);
        for (int index = 0; index < count; index++) {
            var base = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR_WG,
                    context.origin().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
            var ground = level.getBlockState(base.below());
            if (!(ground.is(BlockTags.DIRT) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(BlockTags.TERRACOTTA)
                    || ground.is(Blocks.GRAVEL) || ground.is(BlockTags.SAND) || ground.is(ThemedBlocks.SCREE) || ground.is(ThemedBlocks.MARBLE))) continue;
            if (!level.getFluidState(base).isEmpty() || !level.isEmptyBlock(base)) continue;
            int height = 5 + random.nextInt(9);
            if (base.getY() + height >= level.getMaxBuildHeight()) continue;
            boolean marble = (level.getBiome(base).is(ReduxBiomes.MARBLE_CLIFFS) || level.getBiome(base).is(ReduxBiomes.WOODED_MARBLE_CLIFFS));
            for (int dy = -2; dy < height; dy++) {
                double radius = 1.7 - Math.max(0, dy) / (double)height + noise.field(base.getX(), base.getZ(), 17, 30) * 0.4;
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    if ((dx != 0 || dz != 0) && dx * dx + dz * dz > radius * radius + noise.field(base.getX() + dx, base.getZ() + dz, 7, dy + 40) * 0.6) continue;
                    BlockPos at = base.offset(dx, dy, dz);
                    var old = level.getBlockState(at);
                    if (dy < 0 && !(old.is(BlockTags.DIRT) || old.is(BlockTags.BASE_STONE_OVERWORLD) || old.is(BlockTags.TERRACOTTA) || old.is(Blocks.GRAVEL) || old.is(BlockTags.SAND))) continue;
                    if (dy >= 0 && !old.canBeReplaced()) continue;
                    // Weathering may narrow a layer, but it must not leave disconnected blocks above a gap.
                    if (dy >= 0) {
                        var below = level.getBlockState(at.below());
                        if (!(below.is(BlockTags.DIRT) || below.is(BlockTags.BASE_STONE_OVERWORLD) || below.is(BlockTags.TERRACOTTA)
                                || below.is(Blocks.GRAVEL) || below.is(BlockTags.SAND) || below.is(Blocks.CALCITE) || below.is(Blocks.MOSSY_COBBLESTONE)
                                || below.is(ThemedBlocks.MARBLE) || below.is(ThemedBlocks.SCREE))) continue;
                    }
                    double weathering = noise.unit(at.getX(), at.getZ() + dy * 3, 8, 31);
                    Block rock = marble ? (weathering > 0.7 ? Blocks.CALCITE : ThemedBlocks.MARBLE)
                            : weathering > 0.7 ? Blocks.TUFF : dy < 3 && weathering < 0.3 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE;
                    level.setBlock(at, rock.defaultBlockState(), 2); placed = true;
                }
            }
        }
        return placed;
    }
}
