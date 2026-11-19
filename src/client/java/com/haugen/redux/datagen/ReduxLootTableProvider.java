package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.TreeContent;
import com.haugen.redux.content.wood.WoodContent;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;

public class ReduxLootTableProvider extends FabricBlockLootTableProvider {
    public ReduxLootTableProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generate() {
        for (var block : java.util.List.of(com.haugen.redux.content.biome.ThemedBlocks.YELLOW_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.MARL,
                com.haugen.redux.content.biome.ThemedBlocks.HARDENED_DIRT,
                com.haugen.redux.content.biome.ThemedBlocks.GYPSUM,
                com.haugen.redux.content.biome.ThemedBlocks.DRY_CLAY,
                com.haugen.redux.content.biome.ThemedBlocks.DESERT_LILY,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.RED_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.YELLOW_SHRUB,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_SHRUB,
                com.haugen.redux.content.biome.ThemedBlocks.STUNTED_RED_SHRUB)) dropSelf(block);
        add(com.haugen.redux.content.biome.ThemedBlocks.SMOOTH_BASALT_IRON_ORE,
                block -> createOreDrop(block, net.minecraft.world.item.Items.RAW_IRON));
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
        for (var set : WoodContent.sets()) {
            if (set.tree().assets != TreeContent.Assets.SIMPLE) continue;
            dropSelf(set.tree().sapling);
            add(set.tree().leaves, block -> createLeavesDrops(block, set.tree().sapling, NORMAL_LEAVES_SAPLING_CHANCES));
        }
        add(com.haugen.redux.content.plant.ReduxPlants.GOLDEN_GRASS,
                this::createGrassDrops);
        add(com.haugen.redux.content.plant.ReduxPlants.SHORT_GOLDEN_GRASS,
                this::createGrassDrops);
        add(com.haugen.redux.content.plant.ReduxPlants.GRAPEVINE, block -> createCropDrops(block,
                com.haugen.redux.content.plant.ReduxPlants.GRAPES, com.haugen.redux.content.plant.ReduxPlants.GRAPE_SEEDS,
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(
                        StatePropertiesPredicate.Builder.properties().hasProperty(net.minecraft.world.level.block.CropBlock.AGE, 7))));
    }
}
