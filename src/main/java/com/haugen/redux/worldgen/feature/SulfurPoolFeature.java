package com.haugen.redux.worldgen.feature;

import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class SulfurPoolFeature extends Feature<NoneFeatureConfiguration> {
    private static final net.minecraft.resources.ResourceLocation CRAGS = com.haugen.redux.MinecraftRedux.id("sulfur_crags");
    public SulfurPoolFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        if (!level.isEmptyBlock(origin)) return false;
        var biome = level.getBiome(origin);
        if (biome.is(CRAGS)) return false;
        boolean cave = biome.is(ReduxBiomes.SULFUR_CAVES);
        if (!cave && !aboveSulfurCaves(level, origin)) return false;
        var center = origin.below();
        int radius = 1 + context.random().nextInt(2);
        // Validate the basin and its rim before carving or adding any water.
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                if (Math.abs(x) == radius + 1 && Math.abs(z) == radius + 1) continue;
                BlockPos pos = center.offset(x, 0, z);
                if (!level.ensureCanWrite(pos) || !level.isEmptyBlock(pos.above())
                        || !level.getBlockState(pos).isSolidRender(level, pos)
                        || !suitableFloor(level.getBlockState(pos.below()), cave)) return false;
            }
        }
        var sulfur = StoneContent.SULFUR.base().defaultBlockState();
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                if (Math.abs(x) == radius + 1 && Math.abs(z) == radius + 1) continue;
                BlockPos pos = center.offset(x, 0, z);
                if (Math.abs(x) > radius || Math.abs(z) > radius) {
                    level.setBlock(pos, sulfur, Block.UPDATE_CLIENTS);
                } else {
                    var floor = x == 0 && z == 0 ? DropBlocks.POTENT_SULFUR.defaultBlockState() : sulfur;
                    level.setBlock(pos.below(), floor, Block.UPDATE_CLIENTS);
                    level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        if (level.ensureCanWrite(center.below(2)) && suitableFloor(level.getBlockState(center.below(2)), cave)) {
            level.setBlock(center.below(2), Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(center.below(), DropBlocks.POTENT_SULFUR, 20);
        return true;
    }

    private static boolean aboveSulfurCaves(net.minecraft.world.level.WorldGenLevel level, BlockPos surface) {
        for (int depth = 40; depth <= 88 && surface.getY() - depth > level.getMinBuildHeight(); depth += 12) {
            var biome = level.getBiome(surface.below(depth));
            if (biome.is(ReduxBiomes.SULFUR_CAVES)) return true;
        }
        return false;
    }

    private static boolean suitableFloor(net.minecraft.world.level.block.state.BlockState state, boolean cave) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || !cave && (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND))
                || cave && (state.is(StoneContent.SULFUR.base()) || state.is(StoneContent.CINNABAR.base()));
    }
}
