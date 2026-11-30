package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.BlockTags;

public class ReduxBlockTagProvider extends FabricTagProvider.BlockTagProvider {
    public ReduxBlockTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesLookUp) {
        super(output, registriesLookUp);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        getOrCreateTagBuilder(com.haugen.redux.item.SteelMattockItem.MINEABLE)
                .forceAddTag(BlockTags.MINEABLE_WITH_AXE).forceAddTag(BlockTags.MINEABLE_WITH_PICKAXE);
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(ReduxBlocks.SILVER_ORE, ReduxBlocks.DEEPSLATE_SILVER_ORE);
        getOrCreateTagBuilder(BlockTags.NEEDS_IRON_TOOL).add(ReduxBlocks.SILVER_ORE, ReduxBlocks.DEEPSLATE_SILVER_ORE);
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(ReduxBlocks.DEEPSLATE_TITANIUM_ORE);
        getOrCreateTagBuilder(BlockTags.NEEDS_DIAMOND_TOOL).add(ReduxBlocks.DEEPSLATE_TITANIUM_ORE);
        for (var set : WoodContent.sets()) {
            getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE).add(set.log(), set.planks());
            getOrCreateTagBuilder(BlockTags.LOGS).add(set.log());
            getOrCreateTagBuilder(BlockTags.LOGS_THAT_BURN).add(set.log());
            getOrCreateTagBuilder(BlockTags.PLANKS).add(set.planks());
            set.shapes().forEach((shape, block) -> {
                getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE).add(block);
                getOrCreateTagBuilder(shape.blockTag).add(block);
            });
        }
        for (var set : StoneContent.sets()) {
            for (var block : set.blocks()) getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(block);
            getOrCreateTagBuilder(BlockTags.STAIRS).add(set.stairs());
            getOrCreateTagBuilder(BlockTags.SLABS).add(set.slab());
            getOrCreateTagBuilder(BlockTags.WALLS).add(set.wall());
        }
        StoneContent.decorations().forEach(block -> getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(block));

        for (var set : WoodContent.sets()) {
            getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_HOE).add(set.tree().leaves);
            getOrCreateTagBuilder(BlockTags.LEAVES).add(set.tree().leaves);
            getOrCreateTagBuilder(BlockTags.SAPLINGS).add(set.tree().sapling);
        }
    }
}
