package com.haugen.redux.item;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.event.AddItemGroupEntriesEvent;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxItems;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

public final class ReduxItemGroups {
    private ReduxItemGroups() {
    }

    public static void register() {
        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((group, entries) -> {
            entries.getDisplayStacks().removeIf(stack -> stack.is(Items.SMOKER));
            entries.getSearchTabStacks().removeIf(stack -> stack.is(Items.SMOKER));
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> {
                    entries.accept(ReduxItems.DOGWHISTLE.get());
                    entries.accept(ReduxItems.GLIDER.get());
                    entries.addAfter(Items.COMPASS, ReduxItems.DEPTHMETER.get());
                });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS)
                .register(entries -> {
                    entries.accept(ReduxBlocks.DRIED_GHAST_ITEM);
                    entries.accept(ReduxBlocks.SILVER_ORE);
                    entries.accept(ReduxBlocks.DEEPSLATE_SILVER_ORE);
                    entries.accept(ReduxBlocks.DEEPSLATE_TITANIUM_ORE);
                });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
            for (var set : WoodContent.sets()) {
                entries.accept(set.planks());
                entries.accept(set.log());
                set.shapes().values().forEach(entries::accept);
            }
            for (var set : StoneContent.sets()) set.blocks().forEach(entries::accept);
            StoneContent.decorations().forEach(entries::accept);
        });
    }

    public static void addItemGroupEntries(AddItemGroupEntriesEvent event) {
        if (event.type() == AddItemGroupEntriesEvent.Type.SPAWN_EGGS) {
            event.add(ReduxItems.END_ENDERMAN_SPAWN_EGG.get().getDefaultInstance());
            Stream.of(

                    ReduxItems.COPPER_GOLEM_SPAWN_EGG,
                    ReduxItems.CRAB_SPAWN_EGG,
                    ReduxItems.BARNACLE_SPAWN_EGG,
                    ReduxItems.PENGUIN_SPAWN_EGG,
                    ReduxItems.GLARE_SPAWN_EGG,
                    ReduxItems.ICEOLOGER_SPAWN_EGG,
                    ReduxItems.ILLUSIONER_SPAWN_EGG,
                    ReduxItems.TUFF_GOLEM_SPAWN_EGG,
                    ReduxItems.RASCAL_SPAWN_EGG,
                    ReduxItems.WILDFIRE_SPAWN_EGG
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        } else if (event.type() == AddItemGroupEntriesEvent.Type.NATURAL) {
            Stream.of(
                    ReduxItems.PENGUIN_EGG,
                    ReduxItems.CRAB_EGG
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
            event.add(ReduxBlocks.SILVER_ORE.asItem().getDefaultInstance());
            event.add(ReduxBlocks.DEEPSLATE_SILVER_ORE.asItem().getDefaultInstance());
            event.add(ReduxBlocks.DEEPSLATE_TITANIUM_ORE.asItem().getDefaultInstance());
        } else if (event.type() == AddItemGroupEntriesEvent.Type.REDSTONE) {
            Stream.of(
                    ReduxItems.COPPER_BUTTON,
                    ReduxItems.EXPOSED_COPPER_BUTTON,
                    ReduxItems.WEATHERED_COPPER_BUTTON,
                    ReduxItems.OXIDIZED_COPPER_BUTTON,
                    ReduxItems.WAXED_COPPER_BUTTON,
                    ReduxItems.WAXED_EXPOSED_COPPER_BUTTON,
                    ReduxItems.WAXED_WEATHERED_COPPER_BUTTON,
                    ReduxItems.WAXED_OXIDIZED_COPPER_BUTTON
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        } else if (event.type() == AddItemGroupEntriesEvent.Type.INGREDIENTS) {
            Stream.of(
                    ReduxItems.PENGUIN_FEATHER,
                    ReduxItems.CRAB_CLAW,
                    ReduxItems.CLOTH,
                    ReduxItems.WHITE_ROOT,
                    ReduxItems.ENDER_QUARTZ,
                    ReduxItems.ASH,
                    ReduxItems.ALLIGATOR_SCUTE,
                    ReduxItems.PADDED_SHIELD_TEMPLATE,
                    ReduxItems.RAW_SILVER,
                    ReduxItems.SILVER_INGOT
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        } else if (event.type() == AddItemGroupEntriesEvent.Type.COMBAT) {
            Stream.of(
                    ReduxItems.WILDFIRE_CROWN,
                    ReduxItems.TOTEM_OF_FREEZING,
                    ReduxItems.TOTEM_OF_ILLUSION,
                    ReduxItems.PADDED_SHIELD,
                    ReduxItems.SILVER_SWORD
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        }
    }
}
