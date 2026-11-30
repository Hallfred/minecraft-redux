package com.haugen.redux.content.blackbronze;

import com.haugen.redux.registry.ReduxItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public final class BlackBronzeContent {
    public static final Item INGOT = ReduxItems.register("black_bronze_ingot", new Item(new Item.Properties()));

    // Prototype values: iron harvest level, with durability, speed and damage between iron and diamond.
    private static final Tier TIER = new Tier() {
        public int getUses() { return 900; }
        public float getSpeed() { return 7.0F; }
        public float getAttackDamageBonus() { return 2.5F; }
        public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        public int getEnchantmentValue() { return 18; }
        public Ingredient getRepairIngredient() { return Ingredient.of(INGOT); }
    };

    public static final Item SWORD = ReduxItems.register("black_bronze_sword", new SwordItem(TIER, new Item.Properties()));
    public static final Item PICKAXE = ReduxItems.register("black_bronze_pickaxe", new PickaxeItem(TIER, new Item.Properties()));
    public static final Item AXE = ReduxItems.register("black_bronze_axe", new AxeItem(TIER, new Item.Properties()));
    public static final Item SHOVEL = ReduxItems.register("black_bronze_shovel", new ShovelItem(TIER, new Item.Properties()));
    public static final Item HOE = ReduxItems.register("black_bronze_hoe", new HoeItem(TIER, new Item.Properties()));

    private BlackBronzeContent() {}

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(INGOT));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(PICKAXE);
            entries.accept(AXE);
            entries.accept(SHOVEL);
            entries.accept(HOE);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(SWORD);
            entries.accept(AXE);
        });
    }
}