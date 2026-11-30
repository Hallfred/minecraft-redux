package com.haugen.redux.datagen;

import com.haugen.redux.block.PaleMossCarpetBlock;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.TreeContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxItems;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

public class ReduxLootTableProvider extends FabricBlockLootTableProvider {
    public ReduxLootTableProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generate() {
        DropBlocks.NATURAL_BLOCKS.stream().filter(block -> block != DropBlocks.WILDFLOWERS
                        && block != DropBlocks.SHELF_MUSHROOM && block != DropBlocks.PALE_MOSS_CARPET
                        && block != DropBlocks.CREAKING_HEART)
                .forEach(this::dropSelf);
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        add(DropBlocks.CREAKING_HEART, block -> createSilkTouchDispatchTable(block,
                applyExplosionDecay(block, LootItem.lootTableItem(DropBlocks.RESIN_CLUMP)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune)))));
        add(DropBlocks.PALE_MOSS_CARPET, block -> LootTable.lootTable().withPool(LootPool.lootPool()
                .add(applyExplosionDecay(block, LootItem.lootTableItem(block)
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                        .hasProperty(PaleMossCarpetBlock.BASE, true)))))));
        DropBlocks.POPLAR_FOLIAGE.keySet().stream()
                .filter(leaf -> leaf != DropBlocks.POPLAR_LEAVES)
                .forEach(leaf -> add(leaf,
                        block -> createLeavesDrops(block, WoodContent.POPLAR.tree().sapling, NORMAL_LEAVES_SAPLING_CHANCES)));
        add(DropBlocks.STRAW_BED, block -> createSinglePropConditionTable(block,
                net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        for (var block : java.util.List.of(com.haugen.redux.content.biome.ThemedBlocks.YELLOW_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.RED_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.YELLOW_SHRUB,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_SHRUB,
                com.haugen.redux.content.biome.ThemedBlocks.STUNTED_RED_SHRUB)) dropSelf(block);
        add(com.haugen.redux.content.biome.ThemedBlocks.SMOOTH_BASALT_IRON_ORE,
                block -> createOreDrop(block, net.minecraft.world.item.Items.RAW_IRON));
        for (var ore : java.util.List.of(ReduxBlocks.SILVER_ORE, ReduxBlocks.DEEPSLATE_SILVER_ORE))
            add(ore, block -> createOreDrop(block, ReduxItems.RAW_SILVER.get()));
        add(ReduxBlocks.DEEPSLATE_TITANIUM_ORE,
                block -> createOreDrop(block, com.haugen.redux.content.titanium.TitaniumContent.RAW));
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
        add(DropBlocks.GOLDEN_GRASS,
                this::createGrassDrops);
    }
}
