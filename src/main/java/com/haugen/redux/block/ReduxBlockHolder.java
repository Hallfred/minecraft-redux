package com.haugen.redux.block;

import net.minecraft.world.level.block.Block;
import java.util.function.Supplier;

public record ReduxBlockHolder<T extends Block>(T block) implements Supplier<T> {
    @Override public T get() { return block; }
}
