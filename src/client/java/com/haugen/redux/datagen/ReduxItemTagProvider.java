package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.ItemTags;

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
                shape.itemTag.ifPresent(tag -> getOrCreateTagBuilder(tag).add(block.asItem()));
            });
        }
        for (var set : StoneContent.sets()) {
            getOrCreateTagBuilder(ItemTags.STAIRS).add(set.stairs().asItem());
            getOrCreateTagBuilder(ItemTags.SLABS).add(set.slab().asItem());
            getOrCreateTagBuilder(ItemTags.WALLS).add(set.wall().asItem());
        }

        for (var set : WoodContent.sets()) {
            getOrCreateTagBuilder(ItemTags.LEAVES).add(set.tree().leaves.asItem());
            getOrCreateTagBuilder(ItemTags.SAPLINGS).add(set.tree().sapling.asItem());
        }
    }
}
