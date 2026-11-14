package com.haugen.redux.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;

/** Vanilla two-half placement, also allowing water where SimpleBlockFeature requires upper air. */
public final class SmallDripleafFeature extends Feature<SimpleBlockConfiguration> {
    public SmallDripleafFeature() { super(SimpleBlockConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<SimpleBlockConfiguration> context) {
        var world = context.level();
        var pos = context.origin();
        if (pos.getY() < world.getMinBuildHeight() || pos.getY() + 1 >= world.getMaxBuildHeight()
                || !replaceable(world.getBlockState(pos)) || !replaceable(world.getBlockState(pos.above()))) return false;
        var plant = context.config().toPlace().getState(context.random(), pos);
        if (!plant.is(Blocks.SMALL_DRIPLEAF) || !plant.canSurvive(world, pos)) return false;
        DoublePlantBlock.placeAt(world, plant, pos, 2);
        return true;
    }

    private static boolean replaceable(BlockState state) { return state.isAir() || state.is(Blocks.WATER); }
}
