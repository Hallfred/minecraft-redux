package com.haugen.redux.content.enchantment;

import com.haugen.redux.registry.ReduxDataComponents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

public final class MendingRepair {
    private static final int SERVER_TICK_INTERVAL = 20;
    private static final int REPAIR_INTERVAL = 1200;

    private MendingRepair() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % SERVER_TICK_INTERVAL != 0) return;

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                var mending = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                        .getHolder(Enchantments.MENDING);

                var inventory = player.getInventory();
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                    ItemStack stack = inventory.getItem(slot);
                    if (stack.isEmpty()) continue;

                    boolean hasMending = mending.isPresent()
                            && EnchantmentHelper.getItemEnchantmentLevel(mending.get(), stack) > 0;
                    boolean eligible = stack.isDamaged() && (hasMending || isNetheriteEquipment(stack));
                    if (!eligible) {
                        if (stack.has(ReduxDataComponents.MENDING_REPAIR_TICKS))
                            stack.remove(ReduxDataComponents.MENDING_REPAIR_TICKS);
                        continue;
                    }

                    int ticks = stack.getOrDefault(ReduxDataComponents.MENDING_REPAIR_TICKS, 0)
                            + SERVER_TICK_INTERVAL;
                    if (ticks >= REPAIR_INTERVAL) {
                        stack.setDamageValue(stack.getDamageValue() - 1);
                        ticks -= REPAIR_INTERVAL;
                    }
                    if (ticks == 0) stack.remove(ReduxDataComponents.MENDING_REPAIR_TICKS);
                    else stack.set(ReduxDataComponents.MENDING_REPAIR_TICKS, ticks);
                }
            }
        });
    }

    private static boolean isNetheriteEquipment(ItemStack stack) {
        if (stack.getItem() instanceof TieredItem tieredItem && tieredItem.getTier() == Tiers.NETHERITE) {
            return true;
        }
        return stack.is(Items.NETHERITE_HELMET) || stack.is(Items.NETHERITE_CHESTPLATE)
                || stack.is(Items.NETHERITE_LEGGINGS) || stack.is(Items.NETHERITE_BOOTS);
    }
}