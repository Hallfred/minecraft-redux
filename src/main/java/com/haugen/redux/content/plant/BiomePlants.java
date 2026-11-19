package com.haugen.redux.content.plant;

import com.haugen.redux.block.CattailBlock;
import com.haugen.redux.block.DryGrassBlock;
import com.haugen.redux.block.LavenderBushBlock;
import com.haugen.redux.registry.BlockRegistration;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class BiomePlants {
    public static final CattailBlock CATTAIL = BlockRegistration.withItem("cattail",
            new CattailBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final LavenderBushBlock LAVENDER = BlockRegistration.withItem("lavender",
            new LavenderBushBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ALLIUM)));
    public static final DryGrassBlock GOLDEN_GRASS = (DryGrassBlock) ReduxPlants.GOLDEN_GRASS;
    public static final Block POTTED_GOLDEN_GRASS = pot("golden_grass", GOLDEN_GRASS);
    public static final Block POTTED_LAVENDER = pot("lavender", LAVENDER);
    public static final Block POTTED_DESERT_LILY = pot("desert_lily", com.haugen.redux.content.biome.ThemedBlocks.DESERT_LILY);

    private static Block pot(String name, Block plant) {
        return BlockRegistration.withoutItem("potted_" + name,
                new FlowerPotBlock(plant, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_ALLIUM)));
    }

    private BiomePlants() {}

    public static void register() {
        FlammableBlockRegistry.getDefaultInstance().add(GOLDEN_GRASS, 60, 100);
        FlammableBlockRegistry.getDefaultInstance().add(ReduxPlants.SHORT_GOLDEN_GRASS, 60, 100);
        CompostingChanceRegistry.INSTANCE.add(GOLDEN_GRASS, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(ReduxPlants.SHORT_GOLDEN_GRASS, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(ReduxPlants.AZALEA_FLOWERS, 0.3F);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.addAfter(Blocks.TALL_GRASS, GOLDEN_GRASS);
            entries.accept(CATTAIL);
            entries.accept(LAVENDER);
        });
        for (var plant : java.util.List.of(CATTAIL, LAVENDER)) {
            FlammableBlockRegistry.getDefaultInstance().add(plant, 60, 100);
            CompostingChanceRegistry.INSTANCE.add(plant, 0.65F);
        }
    }
}
