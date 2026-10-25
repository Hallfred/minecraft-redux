package com.haugen.redux.item;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.world.item.CreativeModeTabs;

/**
 * Creative entries for shared material families; feature-specific tabs stay with their feature.
 */
public final class ReduxItemGroups {
    private ReduxItemGroups() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS)
                .register(entries -> entries.accept(ReduxBlocks.DRIED_GHAST_ITEM));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
            for (var set : WoodContent.sets()) {
                entries.accept(set.planks());
                entries.accept(set.log());
                set.shapes().values().forEach(entries::accept);
            }
            entries.accept(ReduxBlocks.PALM_LEAVES);
            entries.accept(ReduxBlocks.PALM_SAPLING);
            entries.accept(ReduxBlocks.COCONUT_CROP);
            for (var set : StoneContent.sets()) set.blocks().forEach(entries::accept);
        });
    }
}
