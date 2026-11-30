package com.haugen.redux.content.titanium;

import com.haugen.redux.registry.ReduxArmorMaterials;
import com.haugen.redux.registry.ReduxItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public final class TitaniumContent {
    public static final Item RAW = ReduxItems.register("raw_titanium", new Item(new Item.Properties()));
    public static final Item INGOT = ReduxItems.register("titanium_ingot", new Item(new Item.Properties()));

    private static final Tier TIER = new Tier() {
        public int getUses() { return 2500; }
        public float getSpeed() { return Tiers.DIAMOND.getSpeed(); }
        public float getAttackDamageBonus() { return Tiers.DIAMOND.getAttackDamageBonus(); }
        public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_DIAMOND_TOOL; }
        public int getEnchantmentValue() { return 15; }
        public Ingredient getRepairIngredient() { return Ingredient.of(INGOT); }
    };

    public static final Item SWORD = ReduxItems.register("titanium_sword", new SwordItem(TIER, new Item.Properties()));
    public static final Item PICKAXE = ReduxItems.register("titanium_pickaxe", new PickaxeItem(TIER, new Item.Properties()));
    public static final Item AXE = ReduxItems.register("titanium_axe", new AxeItem(TIER, new Item.Properties()));
    public static final Item SHOVEL = ReduxItems.register("titanium_shovel", new ShovelItem(TIER, new Item.Properties()));
    public static final Item HOE = ReduxItems.register("titanium_hoe", new HoeItem(TIER, new Item.Properties()));

    public static final Item HELMET = armor(ArmorItem.Type.HELMET);
    public static final Item CHESTPLATE = armor(ArmorItem.Type.CHESTPLATE);
    public static final Item LEGGINGS = armor(ArmorItem.Type.LEGGINGS);
    public static final Item BOOTS = armor(ArmorItem.Type.BOOTS);

    private TitaniumContent() {}

    private static Item armor(ArmorItem.Type type) {
        return ReduxItems.register("titanium_" + type.getName(), new ArmorItem(ReduxArmorMaterials.TITANIUM.holder(), type,
                new Item.Properties().stacksTo(1).durability(type.getDurability(45))));
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(RAW);
            entries.accept(INGOT);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(PICKAXE);
            entries.accept(AXE);
            entries.accept(SHOVEL);
            entries.accept(HOE);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(SWORD);
            entries.accept(AXE);
            entries.accept(HELMET);
            entries.accept(CHESTPLATE);
            entries.accept(LEGGINGS);
            entries.accept(BOOTS);
        });
    }
}