package com.haugen.redux.content.enchantment;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxArmorMaterials;
import com.haugen.redux.registry.ReduxItems;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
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
    private static final Map<Item, ResourceKey<Enchantment>> CATALYSTS = Map.ofEntries(
            Map.entry(Items.SUGAR, Enchantments.DEPTH_STRIDER),
            Map.entry(Items.BLAZE_POWDER, Enchantments.FIRE_ASPECT),
            Map.entry(Items.MAGMA_CREAM, Enchantments.FIRE_PROTECTION),
            Map.entry(Items.FEATHER, Enchantments.FEATHER_FALLING),
            Map.entry(Items.PRISMARINE_CRYSTALS, Enchantments.RESPIRATION),
            Map.entry(Items.RABBIT_FOOT, Enchantments.FORTUNE),
            Map.entry(Items.SLIME_BALL, Enchantments.SILK_TOUCH),
            Map.entry(Items.OBSIDIAN, Enchantments.UNBREAKING),
            Map.entry(Items.PISTON, Enchantments.KNOCKBACK),
            Map.entry(Items.GOLD_INGOT, Enchantments.LOOTING),
            Map.entry(Items.PRISMARINE_SHARD, Enchantments.AQUA_AFFINITY),
            Map.entry(Items.PACKED_ICE, Enchantments.FROST_WALKER),
            Map.entry(Items.CACTUS, Enchantments.THORNS),
            Map.entry(Items.NAUTILUS_SHELL, Enchantments.LOYALTY),
            Map.entry(Items.HEART_OF_THE_SEA, Enchantments.RIPTIDE),
            Map.entry(Items.LIGHTNING_ROD, Enchantments.CHANNELING),
            Map.entry(Items.FIREWORK_ROCKET, Enchantments.MULTISHOT),
            Map.entry(Items.BLAZE_ROD, Enchantments.FLAME),
            Map.entry(Items.ENDER_PEARL, Enchantments.INFINITY),
            Map.entry(Items.SLIME_BLOCK, Enchantments.PUNCH),
            Map.entry(Items.TRIPWIRE_HOOK, Enchantments.QUICK_CHARGE),
            Map.entry(Items.FLINT, Enchantments.PIERCING),
            Map.entry(Items.TROPICAL_FISH, Enchantments.LURE),
            Map.entry(Items.GOLD_NUGGET, Enchantments.LUCK_OF_THE_SEA),
            Map.entry(Items.SOUL_SOIL, Enchantments.SOUL_SPEED),
            Map.entry(Items.ECHO_SHARD, Enchantments.SWIFT_SNEAK),
            Map.entry(Items.AMETHYST_SHARD, ResourceKey.create(Registries.ENCHANTMENT, MinecraftRedux.id("lunge")))
    );
    private static final Map<ResourceKey<Enchantment>, Integer> QUARTZ_EXTENSION = Map.of(
            Enchantments.UNBREAKING, 2,
            Enchantments.RESPIRATION, 2,
            Enchantments.FEATHER_FALLING, 1,
            Enchantments.LOYALTY, 1
    );

    private EnchantingCatalysts() {
    }

    public static boolean isCatalyst(ItemStack stack) {
        return CATALYSTS.containsKey(stack.getItem());
    }

    public static boolean isMedium(ItemStack stack) {
        return stack.is(Items.LAPIS_LAZULI) || stack.is(ReduxItems.ENDER_QUARTZ.get());
    }

    public static int extendedCap(Holder<Enchantment> enchantment) {
        int extension = enchantment.unwrapKey().map(key -> QUARTZ_EXTENSION.getOrDefault(key, 0)).orElse(0);
        return enchantment.value().getMaxLevel() + extension;
    }

    public static Optional<EnchantmentInstance> getOffer(RegistryAccess registryAccess, ItemStack item,
                                                           ItemStack catalyst, ItemStack medium, int offer, int shelves) {
        if (offer < 0 || offer > 2 || !mayEnchant(item) || !isMedium(medium) || item.getCount() != 1) return Optional.empty();
        ResourceKey<Enchantment> key = CATALYSTS.get(catalyst.getItem());
        if (key == null) return Optional.empty();

        var enchantments = registryAccess.registryOrThrow(Registries.ENCHANTMENT);
        Optional<Holder.Reference<Enchantment>> holder = enchantments.getHolder(key);
        if (holder.isEmpty()) return Optional.empty();

        var existing = EnchantmentHelper.getEnchantmentsForCrafting(item);
        int currentLevel = existing.getLevel(holder.get());
        Enchantment enchantment = holder.get().value();
        int normalCap = enchantment.getMaxLevel();
        boolean quartz = medium.is(ReduxItems.ENDER_QUARTZ.get());
        int level = quartz ? normalCap + offer : currentLevel + 1 + offer;
        int requiredShelves = quartz ? switch (offer) {
            case 0 -> 12;
            case 1 -> 14;
            default -> 15;
        } : Math.min(12, (level - 1) * 3);
        if (quartz && extendedCap(holder.get()) == normalCap
                || level > (quartz ? extendedCap(holder.get()) : normalCap) || shelves < requiredShelves
                || !isBook(item) && !enchantment.canEnchant(item)) {
            return Optional.empty();
        }

        if (currentLevel >= level) return Optional.empty();
        for (Holder<Enchantment> current : existing.keySet()) {
            if (!current.equals(holder.get()) && !Enchantment.areCompatible(holder.get(), current)) {
                return Optional.empty();
            }
        }

        return Optional.of(new EnchantmentInstance(holder.get(), level));
    }

    public static boolean isBook(ItemStack stack) {
        return stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK);
    }

    public static boolean mayEnchant(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isBook(stack)) return true;
        Item item = stack.getItem();
        if (item instanceof TieredItem tiered) {
            var tier = tiered.getTier();
            return tier != Tiers.WOOD && tier != Tiers.STONE && tier != Tiers.IRON && tier != Tiers.NETHERITE
                    && tier.getEnchantmentValue() > 0;
        }
        if (item instanceof ArmorItem armor
                && (armor.getMaterial().equals(ArmorMaterials.IRON) || armor.getMaterial().equals(ArmorMaterials.NETHERITE)
                || armor.getMaterial().equals(ReduxArmorMaterials.TITANIUM.holder()))) return false;
        return stack.isDamageableItem() || item.getEnchantmentValue() > 0;
    }
}
