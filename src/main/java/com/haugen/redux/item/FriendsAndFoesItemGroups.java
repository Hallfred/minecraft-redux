package com.haugen.redux.item;

import com.haugen.redux.event.AddItemGroupEntriesEvent;
import com.haugen.redux.registry.FriendsAndFoesItems;

import java.util.stream.Stream;

/**
 * @see net.minecraft.world.item.CreativeModeTabs
 */
public class FriendsAndFoesItemGroups {
    public static void addItemGroupEntries(AddItemGroupEntriesEvent event) {
        if (event.type() == AddItemGroupEntriesEvent.Type.SPAWN_EGGS) {
            Stream.of(

                    FriendsAndFoesItems.COPPER_GOLEM_SPAWN_EGG,

                    FriendsAndFoesItems.CRAB_SPAWN_EGG,
                    FriendsAndFoesItems.BARNACLE_SPAWN_EGG,
                    FriendsAndFoesItems.PENGUIN_SPAWN_EGG,
                    FriendsAndFoesItems.GLARE_SPAWN_EGG,
                    FriendsAndFoesItems.ICEOLOGER_SPAWN_EGG,
                    FriendsAndFoesItems.ILLUSIONER_SPAWN_EGG,
                    FriendsAndFoesItems.MAULER_SPAWN_EGG,
                    FriendsAndFoesItems.MOOBLOOM_SPAWN_EGG,
                    FriendsAndFoesItems.TUFF_GOLEM_SPAWN_EGG,
                    FriendsAndFoesItems.RASCAL_SPAWN_EGG,
                    FriendsAndFoesItems.WILDFIRE_SPAWN_EGG
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        } else if (event.type() == AddItemGroupEntriesEvent.Type.NATURAL) {
            Stream.of(
                    FriendsAndFoesItems.BUTTERCUP,
                    FriendsAndFoesItems.PENGUIN_EGG,
                    FriendsAndFoesItems.CRAB_EGG
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        } else if (event.type() == AddItemGroupEntriesEvent.Type.REDSTONE) {
            Stream.of(
                    FriendsAndFoesItems.COPPER_BUTTON,
                    FriendsAndFoesItems.EXPOSED_COPPER_BUTTON,
                    FriendsAndFoesItems.WEATHERED_COPPER_BUTTON,
                    FriendsAndFoesItems.OXIDIZED_COPPER_BUTTON,
                    FriendsAndFoesItems.WAXED_COPPER_BUTTON,
                    FriendsAndFoesItems.WAXED_EXPOSED_COPPER_BUTTON,
                    FriendsAndFoesItems.WAXED_WEATHERED_COPPER_BUTTON,
                    FriendsAndFoesItems.WAXED_OXIDIZED_COPPER_BUTTON


            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        } else if (event.type() == AddItemGroupEntriesEvent.Type.INGREDIENTS) {
            Stream.of(
                    FriendsAndFoesItems.WILDFIRE_CROWN_FRAGMENT,
                    FriendsAndFoesItems.BARNACLE_TOOTH,
                    FriendsAndFoesItems.PENGUIN_FEATHER,
                    FriendsAndFoesItems.CRAB_CLAW
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        } else if (event.type() == AddItemGroupEntriesEvent.Type.COMBAT) {
            Stream.of(
                    FriendsAndFoesItems.WILDFIRE_CROWN,
                    FriendsAndFoesItems.TOTEM_OF_FREEZING,
                    FriendsAndFoesItems.TOTEM_OF_ILLUSION
            ).map(item -> item.get().getDefaultInstance()).forEach(event::add);
        }
    }
}
