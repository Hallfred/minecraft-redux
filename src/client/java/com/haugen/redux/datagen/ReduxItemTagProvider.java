package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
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
        var mattock = com.haugen.redux.content.steel.SteelContent.MATTOCK;
        getOrCreateTagBuilder(ItemTags.AXES).add(mattock);
        getOrCreateTagBuilder(ItemTags.PICKAXES).add(mattock);
        getOrCreateTagBuilder(ItemTags.BOW_ENCHANTABLE).add(com.haugen.redux.content.steel.SteelContent.COMPOUND_BOW);
        for (var set : WoodContent.sets()) {
            getOrCreateTagBuilder(ItemTags.PLANKS).add(set.planks().asItem());
            getOrCreateTagBuilder(ItemTags.LOGS).add(set.log().asItem());
            getOrCreateTagBuilder(ItemTags.LOGS_THAT_BURN).add(set.log().asItem());
            set.shapes().forEach((shape, block) -> {
                // Vanilla has no item fence-gate category in 1.21.1.
                switch (shape) {
                    case STAIRS -> getOrCreateTagBuilder(ItemTags.WOODEN_STAIRS).add(block.asItem());
                    case SLAB -> getOrCreateTagBuilder(ItemTags.WOODEN_SLABS).add(block.asItem());
                    case FENCE -> getOrCreateTagBuilder(ItemTags.WOODEN_FENCES).add(block.asItem());
                    case DOOR -> getOrCreateTagBuilder(ItemTags.WOODEN_DOORS).add(block.asItem());
                    case TRAPDOOR -> getOrCreateTagBuilder(ItemTags.WOODEN_TRAPDOORS).add(block.asItem());
                    case PRESSURE_PLATE -> getOrCreateTagBuilder(ItemTags.WOODEN_PRESSURE_PLATES).add(block.asItem());
                    case BUTTON -> getOrCreateTagBuilder(ItemTags.WOODEN_BUTTONS).add(block.asItem());
                    case FENCE_GATE -> {
                    }
                }
            });
        }
        for (var set : StoneContent.sets()) {
            getOrCreateTagBuilder(ItemTags.STAIRS).add(set.stairs().asItem());
            getOrCreateTagBuilder(ItemTags.SLABS).add(set.slab().asItem());
            getOrCreateTagBuilder(ItemTags.WALLS).add(set.wall().asItem());
        }

        getOrCreateTagBuilder(ItemTags.LEAVES)
                .add(ReduxBlocks.PALM_LEAVES.asItem());

        getOrCreateTagBuilder(ItemTags.SAPLINGS)
                .add(ReduxBlocks.PALM_SAPLING.asItem());
    }
}
