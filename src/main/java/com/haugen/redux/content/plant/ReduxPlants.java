package com.haugen.redux.content.plant;

import com.haugen.redux.registry.BlockRegistration;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ReduxPlants {
    public static final Block GOLDEN_GRASS = block("golden_grass", new com.haugen.redux.block.DryGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)), true);

    private ReduxPlants() {
    }

    public static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    private static Block block(String id, Block block, boolean item) {
        return item ? BlockRegistration.withItem(id, block) : BlockRegistration.withoutItem(id, block);
    }


    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.accept(GOLDEN_GRASS);
        });
    }
}
