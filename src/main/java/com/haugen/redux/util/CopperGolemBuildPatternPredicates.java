package com.haugen.redux.util;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

public final class CopperGolemBuildPatternPredicates {
    public static final Predicate<BlockState> IS_COPPER_GOLEM_LIGHTNING_ROD_PREDICATE = state -> state != null
            && state.is(Blocks.LIGHTNING_ROD) && state.getValue(LightningRodBlock.FACING) == Direction.UP;

    public static final Predicate<BlockState> IS_GOLEM_HEAD_PREDICATE = state -> state != null && (
            state.is(Blocks.CARVED_PUMPKIN)
                    || state.is(Blocks.JACK_O_LANTERN)
    );

    public static final Predicate<BlockState> IS_COPPER_GOLEM_BODY_PREDICATE = state -> state != null && (
            state.is(Blocks.COPPER_BLOCK)
                    || state.is(Blocks.WEATHERED_COPPER)
                    || state.is(Blocks.EXPOSED_COPPER)
                    || state.is(Blocks.OXIDIZED_COPPER)
                    || state.is(Blocks.WAXED_COPPER_BLOCK)
                    || state.is(Blocks.WAXED_WEATHERED_COPPER)
                    || state.is(Blocks.WAXED_EXPOSED_COPPER)
                    || state.is(Blocks.WAXED_OXIDIZED_COPPER)
    );
}
