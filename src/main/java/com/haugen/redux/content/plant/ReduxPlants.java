package com.haugen.redux.content.plant;

import com.haugen.redux.block.GrapevineBlock;
import com.haugen.redux.registry.BlockRegistration;
import com.haugen.redux.registry.ReduxItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ReduxPlants {
    public static final Block GOLDEN_GRASS = block("golden_grass", new com.haugen.redux.block.DryGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)), true);
    public static final Block SHORT_GOLDEN_GRASS = block("short_golden_grass", new com.haugen.redux.block.DryGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)), true);
    public static final Block AZALEA_FLOWERS = block("azalea_flowers", new PinkPetalsBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.PINK_PETALS)), true);
    public static final Block GRAPEVINE = block("grapevine", new GrapevineBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)), false);
    public static final Item GRAPES = item("grapes", new Item(new Item.Properties().food(food(3, 0.3F))));
    public static final Item GRAPE_SEEDS = item("grape_seeds", new ItemNameBlockItem(GRAPEVINE, new Item.Properties()));

    private ReduxPlants() {
    }

    public static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    private static Block block(String id, Block block, boolean item) {
        return item ? BlockRegistration.withItem(id, block) : BlockRegistration.withoutItem(id, block);
    }

    private static Item item(String id, Item item) {
        return ReduxItems.register(id, item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.accept(GOLDEN_GRASS);
            entries.accept(SHORT_GOLDEN_GRASS);
            entries.accept(AZALEA_FLOWERS);
            entries.accept(GRAPE_SEEDS);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            entries.accept(GRAPES);
        });
    }
}
