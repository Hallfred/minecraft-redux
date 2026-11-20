package com.haugen.redux.worldgen.tree;

import com.haugen.redux.block.ShelfMushroomBlock;
import com.haugen.redux.content.drop.DropBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

public final class ShelfMushroomDecorator extends TreeDecorator {
    public static final MapCodec<ShelfMushroomDecorator> CODEC = MapCodec.unit(ShelfMushroomDecorator::new);

    @Override
    protected TreeDecoratorType<?> type() {
        return ReduxTreePlacers.SHELF_MUSHROOM;
    }

    @Override
    public void place(Context context) {
        if (context.logs().size() < 2 || context.random().nextInt(4) != 0) return;
        var direction = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
        var pos = context.logs().get(1).relative(direction);
        if (context.isAir(pos)) context.setBlock(pos, DropBlocks.SHELF_MUSHROOM.defaultBlockState()
                .setValue(ShelfMushroomBlock.FACING, direction)
                .setValue(ShelfMushroomBlock.STAGE, context.random().nextInt(2)));
    }
}
