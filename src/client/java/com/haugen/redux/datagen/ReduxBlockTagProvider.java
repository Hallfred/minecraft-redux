package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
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
        getOrCreateTagBuilder(com.haugen.redux.item.SteelMattockItem.MINEABLE)
                .forceAddTag(BlockTags.MINEABLE_WITH_AXE).forceAddTag(BlockTags.MINEABLE_WITH_PICKAXE);
        getOrCreateTagBuilder(BlockTags.CROPS).add(com.haugen.redux.content.plant.ReduxPlants.GRAPEVINE);
        for (var set : WoodContent.sets()) {
            getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE).add(set.log(), set.planks());
            getOrCreateTagBuilder(BlockTags.LOGS).add(set.log());
            getOrCreateTagBuilder(BlockTags.LOGS_THAT_BURN).add(set.log());
            getOrCreateTagBuilder(BlockTags.PLANKS).add(set.planks());
            set.shapes().forEach((shape, block) -> {
                getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE).add(block);
                var tag = switch (shape) {
                    case STAIRS -> BlockTags.WOODEN_STAIRS;
                    case SLAB -> BlockTags.WOODEN_SLABS;
                    case FENCE -> BlockTags.WOODEN_FENCES;
                    case FENCE_GATE -> BlockTags.FENCE_GATES;
                    case DOOR -> BlockTags.WOODEN_DOORS;
                    case TRAPDOOR -> BlockTags.WOODEN_TRAPDOORS;
                    case PRESSURE_PLATE -> BlockTags.WOODEN_PRESSURE_PLATES;
                    case BUTTON -> BlockTags.WOODEN_BUTTONS;
                };
                getOrCreateTagBuilder(tag).add(block);
            });
        }
        for (var set : StoneContent.sets()) {
            for (var block : set.blocks()) getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(block);
            getOrCreateTagBuilder(BlockTags.STAIRS).add(set.stairs());
            getOrCreateTagBuilder(BlockTags.SLABS).add(set.slab());
            getOrCreateTagBuilder(BlockTags.WALLS).add(set.wall());
        }
        StoneContent.decorations().forEach(block -> getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(block));

        // Assign blocks that are mineable with a hoe (standard for leaves)
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_HOE)
                .add(ReduxBlocks.PALM_LEAVES);

        // Add blocks to vanilla material categorizations
        getOrCreateTagBuilder(BlockTags.LEAVES)
                .add(ReduxBlocks.PALM_LEAVES);

        getOrCreateTagBuilder(BlockTags.SAPLINGS)
                .add(ReduxBlocks.PALM_SAPLING);



    }
}
