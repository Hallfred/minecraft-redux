package com.haugen.redux.registry;

import com.haugen.redux.compat.version.VersionedRegistryHolder;
import com.haugen.redux.event.item.RegisterBrewingRecipesEvent;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;

/**
 * @see net.minecraft.world.item.alchemy.PotionBrewing
 */
public final class ReduxRecipes {
    public static void registerBrewingRecipes(RegisterBrewingRecipesEvent event) {
        event.registrator().accept(Potions.AWKWARD, ReduxItems.WHITE_ROOT.get(), ReduxPotions.RESTORATION.holder());
        event.registrator().accept(Potions.AWKWARD, ReduxItems.CRAB_CLAW.get(), VersionedRegistryHolder.get(ReduxPotions.REACHING));
        event.registrator().accept(VersionedRegistryHolder.get(ReduxPotions.REACHING), Items.REDSTONE, VersionedRegistryHolder.get(ReduxPotions.LONG_REACHING));
        event.registrator().accept(VersionedRegistryHolder.get(ReduxPotions.REACHING), Items.GLOWSTONE_DUST, VersionedRegistryHolder.get(ReduxPotions.STRONG_REACHING));

        event.registrator().accept(Potions.AWKWARD, ReduxItems.PENGUIN_FEATHER.get(), VersionedRegistryHolder.get(ReduxPotions.GLIDING));
        event.registrator().accept(VersionedRegistryHolder.get(ReduxPotions.GLIDING), Items.REDSTONE, VersionedRegistryHolder.get(ReduxPotions.LONG_GLIDING));
        event.registrator().accept(VersionedRegistryHolder.get(ReduxPotions.GLIDING), Items.GLOWSTONE_DUST, VersionedRegistryHolder.get(ReduxPotions.STRONG_GLIDING));
    }
}
