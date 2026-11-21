package com.haugen.redux.content.plant;

import com.haugen.redux.block.CattailBlock;
import com.haugen.redux.block.DryGrassBlock;
import com.haugen.redux.registry.BlockRegistration;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ReduxPlants {
    public static final DryGrassBlock GOLDEN_GRASS = BlockRegistration.withItem("golden_grass",
            new DryGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
    public static final CattailBlock CATTAIL = BlockRegistration.withItem("cattail",
            new CattailBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final Block POTTED_GOLDEN_GRASS = BlockRegistration.withoutItem("potted_golden_grass",
            new FlowerPotBlock(GOLDEN_GRASS, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_ALLIUM)));

    private ReduxPlants() {
    }

    public static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    public static void register() {
        FlammableBlockRegistry flammable = FlammableBlockRegistry.getDefaultInstance();
        flammable.add(GOLDEN_GRASS, 60, 100);
        flammable.add(CATTAIL, 60, 100);
        CompostingChanceRegistry.INSTANCE.add(GOLDEN_GRASS, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(CATTAIL, 0.65F);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.addAfter(Blocks.TALL_GRASS, GOLDEN_GRASS);
            entries.accept(CATTAIL);
        });
    }
}
