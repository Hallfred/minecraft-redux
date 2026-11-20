package com.haugen.redux.worldgen.tree;

import com.haugen.redux.content.drop.DropBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

public final class CreakingHeartDecorator extends TreeDecorator {
    public static final MapCodec<CreakingHeartDecorator> CODEC = MapCodec.unit(CreakingHeartDecorator::new);

    @Override
    protected TreeDecoratorType<?> type() {
        return ReduxTreePlacers.CREAKING_HEART;
    }

    @Override
    public void place(Context context) {
        if (context.random().nextInt(7) != 0) return;
        for (BlockPos pos : context.logs()) {
            if (context.logs().contains(pos.below()) && context.logs().contains(pos.above())) {
                context.setBlock(pos, DropBlocks.CREAKING_HEART.defaultBlockState());
                return;
            }
        }
    }
}
