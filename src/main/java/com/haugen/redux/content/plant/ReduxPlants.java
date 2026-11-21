package com.haugen.redux.content.plant;

import com.haugen.redux.block.CattailBlock;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.registry.BlockRegistration;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ReduxPlants {
    public static final CattailBlock CATTAIL = BlockRegistration.withItem("cattail",
            new CattailBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final Block POTTED_GOLDEN_GRASS = BlockRegistration.withoutItem("potted_golden_grass",
            new FlowerPotBlock(DropBlocks.GOLDEN_GRASS, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_ALLIUM)));

    private ReduxPlants() {
    }

    public static void register() {
        FlammableBlockRegistry flammable = FlammableBlockRegistry.getDefaultInstance();
        flammable.add(CATTAIL, 60, 100);
        CompostingChanceRegistry.INSTANCE.add(CATTAIL, 0.65F);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.accept(CATTAIL);
        });
    }
}
