package com.haugen.redux.item;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.ReduxEntities;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registers the alligator's Creative-mode spawn egg. */
public final class AlligatorItems {
    // Outer shell: swamp olive; flecks: muted sandstone.
    public static final Item ALLIGATOR_SPAWN_EGG = Registry.register(
            BuiltInRegistries.ITEM,
            MinecraftRedux.id("alligator_spawn_egg"),
            new SpawnEggItem(ReduxEntities.ALLIGATOR, 0x52613D, 0xB3A07A, new Item.Properties())
    );

    private AlligatorItems() { }

    /** Called once from ReduxEntities.register(), after the entity is registered. */
    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS)
                .register(entries -> entries.accept(ALLIGATOR_SPAWN_EGG));
    }
}
