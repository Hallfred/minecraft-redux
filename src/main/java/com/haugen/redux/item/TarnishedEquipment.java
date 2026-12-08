package com.haugen.redux.item;

import com.haugen.redux.registry.ReduxDataComponents;
import net.minecraft.world.item.ItemStack;

public final class TarnishedEquipment {
    private TarnishedEquipment() {}

    public static boolean isTarnished(ItemStack stack) {
        return stack.isDamageableItem() && stack.getOrDefault(ReduxDataComponents.TARNISHED, false);
    }

    public static ItemStack carryTarnish(ItemStack result, ItemStack first, ItemStack second) {
        if (result.isDamageableItem() && (isTarnished(first) || isTarnished(second))) {
            result.set(ReduxDataComponents.TARNISHED, true);
        }
        return result;
    }
}
