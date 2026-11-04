package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;

import java.util.concurrent.CompletableFuture;

public class ReduxLootTableProvider extends FabricBlockLootTableProvider {
    public ReduxLootTableProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generate() {
        for (var set : WoodContent.sets()) {
            dropSelf(set.planks());
            dropSelf(set.log());
            set.shapes().forEach((shape, block) -> {
                switch (shape) {
                    case SLAB -> add(block, this::createSlabItemTable);
                    case DOOR -> add(block, this::createDoorTable);
                    default -> dropSelf(block);
                }
            });
        }
        for (var set : StoneContent.sets()) {
            dropSelf(set.base());
            dropSelf(set.stairs());
            add(set.slab(), this::createSlabItemTable);
            dropSelf(set.wall());
        }
        StoneContent.decorations().forEach(this::dropSelf);
        dropSelf(ReduxBlocks.PALM_SAPLING);

        // Specialized leaves drop behavior:
        // Automatically handles dropping itself with Silk Touch/Shears,
        // and handles random sapling/stick drops under standard conditions.
        add(ReduxBlocks.PALM_LEAVES, block ->
                createLeavesDrops(block, ReduxBlocks.PALM_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES)
        );

        add(com.haugen.redux.content.plant.ReduxPlants.GOLDEN_GRASS,
                this::createGrassDrops);
        add(com.haugen.redux.content.plant.ReduxPlants.GRAPEVINE, block -> createCropDrops(block,
                com.haugen.redux.content.plant.ReduxPlants.GRAPES, com.haugen.redux.content.plant.ReduxPlants.GRAPE_SEEDS,
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(
                        StatePropertiesPredicate.Builder.properties().hasProperty(net.minecraft.world.level.block.CropBlock.AGE, 7))));
    }
}
