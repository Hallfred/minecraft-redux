package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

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
        dropSelf(ReduxBlocks.PALM_SAPLING);

        // Specialized leaves drop behavior:
        // Automatically handles dropping itself with Silk Touch/Shears,
        // and handles random sapling/stick drops under standard conditions.
        add(ReduxBlocks.PALM_LEAVES, block ->
                createLeavesDrops(block, ReduxBlocks.PALM_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES)
        );

        // --- COCONUT CROP LOOT TABLE ---

        // 1. Build a condition that checks if the block's AGE property equals 2 (fully grown)
        LootItemBlockStatePropertyCondition.Builder isFullyGrownCondition =
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(ReduxBlocks.COCONUT_CROP)
                        .setProperties(StatePropertiesPredicate.Builder.properties()
                                .hasProperty(BlockStateProperties.AGE_2, 2)
                        );

        // 2. Add the custom loot table builder for your crop
        this.add(ReduxBlocks.COCONUT_CROP,
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                // Target the block's associated item form as the drop
                                .add(LootItem.lootTableItem(ReduxBlocks.COCONUT_CROP.asItem())
                                        // Apply a conditional count modifier
                                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(3.0F))
                                                .when(isFullyGrownCondition)
                                        )
                                )
                )
        );
        dropSelf(com.haugen.redux.content.plant.ReduxPlants.PRICKLY_PEAR);
        add(com.haugen.redux.content.plant.ReduxPlants.GOLDEN_GRASS, block -> createShearsOnlyDrop(block).withPool(
                LootPool.lootPool().add(LootItem.lootTableItem(com.haugen.redux.content.plant.ReduxPlants.GRAPE_SEEDS))
                        .when(net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition.randomChance(0.125F))));
        add(com.haugen.redux.content.plant.ReduxPlants.GRAPEVINE, block -> createCropDrops(block,
                com.haugen.redux.content.plant.ReduxPlants.GRAPES, com.haugen.redux.content.plant.ReduxPlants.GRAPE_SEEDS,
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(
                        StatePropertiesPredicate.Builder.properties().hasProperty(net.minecraft.world.level.block.CropBlock.AGE, 7))));
    }
}
