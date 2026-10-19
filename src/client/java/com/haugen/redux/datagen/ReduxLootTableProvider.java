package com.haugen.redux.datagen;

import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class ReduxLootTableProvider extends FabricBlockLootTableProvider {
    public ReduxLootTableProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generate() {
        // Standard drop-self loot tables (drops 1 copy of itself when mined)
        dropSelf(ReduxBlocks.PALM_PLANKS);
        dropSelf(ReduxBlocks.PALM_LOG);
        dropSelf(ReduxBlocks.PALM_SAPLING);

        // Specialized leaves drop behavior:
        // Automatically handles dropping itself with Silk Touch/Shears,
        // and handles random sapling/stick drops under standard conditions.
        add(ReduxBlocks.PALM_LEAVES, block ->
                createLeavesDrops(block, ReduxBlocks.PALM_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES)
        );
    }
}
