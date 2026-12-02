package com.haugen.redux.content.enchantment;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;

public final class EnchantingCatalysts {
    private static final Map<Item, ResourceKey<Enchantment>> CATALYSTS = Map.of(
            Items.SUGAR, Enchantments.DEPTH_STRIDER,
            Items.BLAZE_POWDER, Enchantments.FIRE_ASPECT,
            Items.MAGMA_CREAM, Enchantments.FIRE_PROTECTION,
            Items.RABBIT_FOOT, Enchantments.FEATHER_FALLING,
            Items.PUFFERFISH, Enchantments.RESPIRATION,
            Items.GLOWSTONE_DUST, Enchantments.FORTUNE,
            Items.SLIME_BALL, Enchantments.SILK_TOUCH,
            Items.PHANTOM_MEMBRANE, Enchantments.UNBREAKING,
            Items.GHAST_TEAR, Enchantments.MENDING
    );

    private EnchantingCatalysts() {
    }

    public static boolean isCatalyst(ItemStack stack) {
        return CATALYSTS.containsKey(stack.getItem());
    }

    public static Optional<EnchantmentInstance> getOffer(RegistryAccess registryAccess, ItemStack item,
                                                           ItemStack catalyst, int offer, int power) {
        if (offer < 0 || offer > 2 || !isEligibleItem(item)) return Optional.empty();
        ResourceKey<Enchantment> key = CATALYSTS.get(catalyst.getItem());
        if (key == null) return Optional.empty();

        var enchantments = registryAccess.registryOrThrow(Registries.ENCHANTMENT);
        Optional<Holder.Reference<Enchantment>> holder = enchantments.getHolder(key);
        if (holder.isEmpty()) return Optional.empty();

        int level = offer + 1;
        Enchantment enchantment = holder.get().value();
        if (level > enchantment.getMaxLevel() || offer > 0 && power < enchantment.getMinCost(level)
                || !item.is(Items.BOOK) && !enchantment.canEnchant(item)) {
            return Optional.empty();
        }

        var existing = EnchantmentHelper.getEnchantmentsForCrafting(item);
        int currentLevel = existing.getLevel(holder.get());
        if (currentLevel >= level) return Optional.empty();
        for (Holder<Enchantment> current : existing.keySet()) {
            if (!current.equals(holder.get()) && !Enchantment.areCompatible(holder.get(), current)) {
                return Optional.empty();
            }
        }

        return Optional.of(new EnchantmentInstance(holder.get(), level));
    }

    private static boolean isEligibleItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(Items.BOOK)) return true;
        Item item = stack.getItem();
        if (item instanceof TieredItem tiered
                && (tiered.getTier() == Tiers.WOOD || tiered.getTier() == Tiers.STONE || tiered.getTier() == Tiers.IRON)) {
            return false;
        }
        return item != Items.IRON_HELMET && item != Items.IRON_CHESTPLATE
                && item != Items.IRON_LEGGINGS && item != Items.IRON_BOOTS
                && item.getEnchantmentValue() > 0;
    }
}