package com.haugen.redux.util;

import com.google.common.base.Suppliers;
import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;
import com.haugen.redux.registry.ReduxBlocks;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

@SuppressWarnings({"rawtypes", "unchecked"})
public final class WaxableBlocksMap {
    public static final Supplier<BiMap<Block, Block>> WAXED_TO_UNWAXED_BLOCKS = Suppliers.memoize(() -> (BiMap) ImmutableBiMap.builder()
            .put(ReduxBlocks.WAXED_COPPER_BUTTON.get(), ReduxBlocks.COPPER_BUTTON.get())
            .put(ReduxBlocks.WAXED_EXPOSED_COPPER_BUTTON.get(), ReduxBlocks.EXPOSED_COPPER_BUTTON.get())
            .put(ReduxBlocks.WAXED_WEATHERED_COPPER_BUTTON.get(), ReduxBlocks.WEATHERED_COPPER_BUTTON.get())
            .put(ReduxBlocks.WAXED_OXIDIZED_COPPER_BUTTON.get(), ReduxBlocks.OXIDIZED_COPPER_BUTTON.get())


            .build());

    public static final Supplier<BiMap<Block, Block>> UNWAXED_TO_WAXED_BLOCKS = Suppliers.memoize(() -> (BiMap) ImmutableBiMap.builder()
            .put(ReduxBlocks.COPPER_BUTTON.get(), ReduxBlocks.WAXED_COPPER_BUTTON.get())
            .put(ReduxBlocks.EXPOSED_COPPER_BUTTON.get(), ReduxBlocks.WAXED_EXPOSED_COPPER_BUTTON.get())
            .put(ReduxBlocks.WEATHERED_COPPER_BUTTON.get(), ReduxBlocks.WAXED_WEATHERED_COPPER_BUTTON.get())
            .put(ReduxBlocks.OXIDIZED_COPPER_BUTTON.get(), ReduxBlocks.WAXED_OXIDIZED_COPPER_BUTTON.get())


            .build());
}