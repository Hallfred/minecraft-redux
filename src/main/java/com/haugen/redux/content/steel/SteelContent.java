package com.haugen.redux.content.steel;

import com.haugen.redux.item.ScytheItem;
import com.haugen.redux.registry.ReduxItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Steel is reserved for specialised tools, rather than a general equipment tier. */
public final class SteelContent {
    public static final Item INGOT = ReduxItems.register("steel_ingot", new Item(new Item.Properties()));
    public static final Item NUGGET = ReduxItems.register("steel_nugget", new Item(new Item.Properties()));
    public static final Item SCYTHE = ReduxItems.register("scythe", new ScytheItem(new Item.Properties().durability(512)));
    public static final com.haugen.redux.item.SteelMattockItem MATTOCK = ReduxItems.register("steel_mattock",
            new com.haugen.redux.item.SteelMattockItem(new Item.Properties()));
    public static final com.haugen.redux.item.CompoundBowItem COMPOUND_BOW = ReduxItems.register("compound_bow",
            new com.haugen.redux.item.CompoundBowItem(new Item.Properties()));
    // Preserve the vanilla identity for sheep, dispensers, loot predicates and mod interactions.
    public static final Item SHEARS = Items.SHEARS;

    private SteelContent() {}

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(MATTOCK);
            entries.accept(SCYTHE);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> entries.accept(COMPOUND_BOW));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(INGOT);
            entries.accept(NUGGET);
        });
    }
}
