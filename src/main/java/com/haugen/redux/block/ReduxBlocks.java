package com.haugen.redux.block;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.grower.TreeGrower; // Adjust path if using a version where TreeGrower moved
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public class ReduxBlocks {
    // Defines a tag: namespaced under your mod or a common convention
    public static final TagKey<Block> COCOA_LOGS = TagKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("redux", "cocoa_logs")
    );

    private static final List<Block> BLOCKS_TO_TAB = new ArrayList<>();

    // --- REGISTRATIONS ---
    public static final Block PALM_PLANKS = registerPlanks("palm_planks", Blocks.OAK_PLANKS);
    public static final Block PALM_LOG = registerLog("palm_log", Blocks.OAK_LOG);
    public static final Block PALM_LEAVES = registerLeaves("palm_leaves", Blocks.OAK_LEAVES);
    public static final Block PALM_SAPLING = registerPalmSapling("palm_sapling", Blocks.OAK_SAPLING,
            new TreeGrower(
                    "minecraft-redux:palm",
                    Optional.empty(),
                    Optional.of(ReduxConfiguredFeatures.PALM),
                    Optional.empty()
            ));
    public static final Block COCONUT_CROP = register("coconut",
            new CoconutBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COCOA)));


    // --- REUSABLE HELPERS ---
    private static Block registerPlanks(String name, Block vanillaCopy) {
        return register(name, new Block(BlockBehaviour.Properties.ofFullCopy(vanillaCopy)));
    }

    private static Block registerLog(String name, Block vanillaCopy) {
        return register(name, new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(vanillaCopy)));
    }

    private static Block registerLeaves(String name, Block vanillaCopy) {
        return register(name, new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(vanillaCopy).noOcclusion()));
    }

    private static Block registerPalmSapling(String name, Block vanillaCopy, TreeGrower grower) {
        return register(name, new PalmSaplingBlock(
                grower, BlockBehaviour.Properties.ofFullCopy(vanillaCopy)));
    }

    private static Block register(String name, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(name), block);
        Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(name), new BlockItem(block, name.equals("coconut")
                ? new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())
                : new Item.Properties()));
        BLOCKS_TO_TAB.add(block);
        return block;
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS)
                .register(entries -> BLOCKS_TO_TAB.forEach(entries::accept));
    }
}
