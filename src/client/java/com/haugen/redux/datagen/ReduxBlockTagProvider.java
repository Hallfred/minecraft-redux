package com.haugen.redux.datagen;

import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.mobs.init.FriendsAndFoesBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.BlockTags;

import java.util.concurrent.CompletableFuture;

public class ReduxBlockTagProvider extends FabricTagProvider.BlockTagProvider {
    public ReduxBlockTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesLookUp) {
        super(output, registriesLookUp);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        getOrCreateTagBuilder(BlockTags.CROPS).add(com.haugen.redux.plant.ReduxPlants.GRAPEVINE);
        // Assign blocks that are mineable with an axe
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE)
                .add(ReduxBlocks.PALM_LOG)
                .add(ReduxBlocks.PALM_PLANKS);

        // Assign blocks that are mineable with a hoe (standard for leaves)
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_HOE)
                .add(ReduxBlocks.PALM_LEAVES)
                .add(FriendsAndFoesBlocks.BUTTERCUP.get());

        // Add blocks to vanilla material categorizations
        getOrCreateTagBuilder(BlockTags.LOGS)
                .add(ReduxBlocks.PALM_LOG);

        getOrCreateTagBuilder(BlockTags.LEAVES)
                .add(ReduxBlocks.PALM_LEAVES);

        getOrCreateTagBuilder(BlockTags.SAPLINGS)
                .add(ReduxBlocks.PALM_SAPLING);

        getOrCreateTagBuilder(BlockTags.PLANKS)
                .add(ReduxBlocks.PALM_PLANKS);

        getOrCreateTagBuilder(BlockTags.LOGS_THAT_BURN)
                .add(ReduxBlocks.PALM_LOG);

        getOrCreateTagBuilder(ReduxBlocks.COCOA_LOGS)
                .add(ReduxBlocks.PALM_LOG);

    }
}
