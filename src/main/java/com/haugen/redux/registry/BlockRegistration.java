package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Register a block with or without its item, without creative-tab side effects.
 */
public final class BlockRegistration {
    private BlockRegistration() {
    }

    public static <T extends Block> T withItem(String path, T block) {
        return withItem(path, block, new Item.Properties());
    }

    public static <T extends Block> T withItem(String path, T block, Item.Properties itemProperties) {
        withoutItem(path, block);
        // Register directly so block initialization cannot recursively initialize ReduxItems.
        Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(path), new BlockItem(block, itemProperties));
        return block;
    }

    public static <T extends Block> T withoutItem(String path, T block) {
        return Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(path), block);
    }
}
