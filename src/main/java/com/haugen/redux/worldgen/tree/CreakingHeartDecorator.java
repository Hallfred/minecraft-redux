package com.haugen.redux.worldgen.tree;

import com.haugen.redux.block.CreakingHeartBlock;
import com.haugen.redux.content.drop.DropBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

public final class CreakingHeartDecorator extends TreeDecorator {
    public static final MapCodec<CreakingHeartDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).optionalFieldOf("probability", 0.05F).forGetter(decorator -> decorator.probability)
    ).apply(instance, CreakingHeartDecorator::new));

    private final float probability;

    public CreakingHeartDecorator(float probability) {
        this.probability = probability;
    }

    @Override
    protected TreeDecoratorType<?> type() {
        return ReduxTreePlacers.CREAKING_HEART;
    }

    @Override
    public void place(Context context) {
        if (context.logs().isEmpty() || context.random().nextFloat() >= probability) return;
        int trunkBase = context.logs().getFirst().getY();
        var candidates = context.logs().stream().filter(pos -> pos.getY() >= trunkBase + 2
                && context.logs().contains(pos.below()) && context.logs().contains(pos.above())).toList();
        if (!candidates.isEmpty()) {
            BlockPos pos = candidates.get(context.random().nextInt(candidates.size()));
            context.setBlock(pos, DropBlocks.CREAKING_HEART.defaultBlockState()
                    .setValue(CreakingHeartBlock.STATE, CreakingHeartBlock.HeartState.DORMANT)
                    .setValue(CreakingHeartBlock.NATURAL, true));
        }
    }
}
