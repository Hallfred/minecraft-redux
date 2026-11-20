package com.haugen.redux.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;

public final class FallenLogFeature extends Feature<SimpleBlockConfiguration> {
    public FallenLogFeature() {
        super(SimpleBlockConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<SimpleBlockConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var start = context.origin();
        var direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        var log = context.config().toPlace().getState(random, start);
        if (!log.hasProperty(RotatedPillarBlock.AXIS)) return false;
        int length = 3 + random.nextInt(3);
        for (int i = 0; i < length; i++) {
            BlockPos pos = start.relative(direction, i);
            if (!level.ensureCanWrite(pos) || !level.isEmptyBlock(pos)
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        }
        for (int i = 0; i < length; i++) {
            level.setBlock(start.relative(direction, i), log.setValue(RotatedPillarBlock.AXIS, direction.getAxis()),
                    Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
