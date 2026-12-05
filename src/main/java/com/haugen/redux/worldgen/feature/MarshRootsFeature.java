package com.haugen.redux.worldgen.feature;

import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.worldgen.StructureClearance;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class MarshRootsFeature extends Feature<NoneFeatureConfiguration> {
    public MarshRootsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var origin = context.origin();
        if (!level.getBlockState(origin).is(Blocks.WATER) || origin.getY() < level.getSeaLevel() - 3) return false;

        boolean placed = false;
        for (int attempt = 0; attempt < 7; attempt++) {
            BlockPos pos = attempt == 0 ? origin : origin.offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
            var ground = level.getBlockState(pos.below());
            if (!ground.is(BlockTags.DIRT) && !ground.is(Blocks.MUD) && !ground.is(ThemedBlocks.PEAT_MUD)) continue;
            int height = 1 + random.nextInt(3);
            int grown = 0;
            for (; grown < height; grown++) {
                BlockPos at = pos.above(grown);
                boolean wet = level.getBlockState(at).is(Blocks.WATER) && level.getFluidState(at).isSource();
                if ((!wet && !level.isEmptyBlock(at)) || !level.ensureCanWrite(at) || StructureClearance.protects(level, at)) break;
                level.setBlock(at, Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, wet),
                        Block.UPDATE_CLIENTS);
            }
            if (grown == 0) continue;
            placed = true;
            BlockPos tip = pos.above(grown);
            if (attempt == 0 && random.nextInt(5) == 0 && level.isEmptyBlock(tip)
                    && level.ensureCanWrite(tip) && !StructureClearance.protects(level, tip)) {
                var candle = Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true);
                if (candle.canSurvive(level, tip)) level.setBlock(tip, candle, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }
}
