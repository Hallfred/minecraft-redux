package com.haugen.redux.datagen;

import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.ItemTags;

import java.util.concurrent.CompletableFuture;

public class ReduxItemTagProvider extends FabricTagProvider.ItemTagProvider {
    public ReduxItemTagProvider(
            FabricDataOutput output,
            CompletableFuture<HolderLookup.Provider> registryLookup
    ) {
        super(output, registryLookup);
    }

    @Override
    protected void addTags(HolderLookup.Provider registryLookup) {
        getOrCreateTagBuilder(ItemTags.PLANKS)
                .add(ReduxBlocks.PALM_PLANKS.asItem());

        getOrCreateTagBuilder(ItemTags.LOGS)
                .add(ReduxBlocks.PALM_LOG.asItem());

        getOrCreateTagBuilder(ItemTags.LOGS_THAT_BURN)
                .add(ReduxBlocks.PALM_LOG.asItem());

        getOrCreateTagBuilder(ItemTags.LEAVES)
                .add(ReduxBlocks.PALM_LEAVES.asItem());

        getOrCreateTagBuilder(ItemTags.SAPLINGS)
                .add(ReduxBlocks.PALM_SAPLING.asItem());
    }
}