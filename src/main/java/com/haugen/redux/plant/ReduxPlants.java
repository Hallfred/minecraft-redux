package com.haugen.redux.plant;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.DryShrubBlock;
import com.haugen.redux.block.GrapevineBlock;
import com.haugen.redux.block.PricklyPearBlock;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ReduxPlants {
    public static final Block GOLDEN_GRASS = block("golden_grass", new DryShrubBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)), true);
    public static final Block TUMBLEWEED = block("tumbleweed", new DryShrubBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DEAD_BUSH)), true);
    public static final Block PRICKLY_PEAR = block("prickly_pear", new PricklyPearBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH).randomTicks()), true);
    public static final Block FLOWERING_CACTUS = block("flowering_cactus", new PricklyPearBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH).randomTicks()), true);
    public static final Block GRAPEVINE = block("grapevine", new GrapevineBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)), false);
    public static final Item GRAPES = item("grapes", new Item(new Item.Properties().food(food(3, 0.3F))));
    public static final Item PRICKLY_PEAR_FRUIT = item("prickly_pear_fruit", new Item(new Item.Properties().food(food(3, 0.4F))));
    public static final Item GRAPE_SEEDS = item("grape_seeds", new ItemNameBlockItem(GRAPEVINE, new Item.Properties()));
    private ReduxPlants() {}
    public static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }
    private static Block block(String id, Block block, boolean item) {
        Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(id), block);
        if (item) item(id, new BlockItem(block, new Item.Properties()));
        return block;
    }
    private static Item item(String id, Item item) { return Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(id), item); }
    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.accept(GOLDEN_GRASS); entries.accept(TUMBLEWEED); entries.accept(PRICKLY_PEAR); entries.accept(FLOWERING_CACTUS); entries.accept(GRAPE_SEEDS);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> { entries.accept(GRAPES); entries.accept(PRICKLY_PEAR_FRUIT); });
    }
}
