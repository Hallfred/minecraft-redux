package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Common item registration. Feature packages own their item declarations. */
public final class ReduxItems {
    private ReduxItems() {}

    public static <T extends Item> T register(String path, T item) {
        return Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(path), item);
    }
}
