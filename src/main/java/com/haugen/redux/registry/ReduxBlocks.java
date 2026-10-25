package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.CoconutBlock;
import com.haugen.redux.block.DriedGhastBlock;
import com.haugen.redux.block.PalmSaplingBlock;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.Optional;

/**
 * Shared block declarations. Repeated material definitions live in content.wood/content.stone.
 */
public final class ReduxBlocks {
    public static final Block ALLIGATOR_EGG = BlockRegistration.withItem("alligator_egg",
            new com.haugen.redux.block.AlligatorEggBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TURTLE_EGG)));
    public static final Block TORTOISE_EGG = BlockRegistration.withItem("tortoise_egg",
            new com.haugen.redux.block.TortoiseEggBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TURTLE_EGG)));
    public static final TagKey<Block> COCOA_LOGS = TagKey.create(Registries.BLOCK, MinecraftRedux.id("cocoa_logs"));
    // Stable handles retained for existing worldgen, behaviors, and feature code.
    public static final Block PALM_PLANKS = WoodContent.PALM.planks();
    public static final Block PALM_LOG = WoodContent.PALM.log();
    public static final Block PALM_LEAVES = BlockRegistration.withItem("palm_leaves",
            new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).noOcclusion()));
    public static final Block PALM_SAPLING = BlockRegistration.withItem("palm_sapling",
            new PalmSaplingBlock(new TreeGrower("minecraft-redux:palm", Optional.empty(),
                    Optional.of(ReduxConfiguredFeatures.PALM), Optional.empty()),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
    public static final Block COCONUT_CROP = BlockRegistration.withItem("coconut",
            new CoconutBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COCOA)),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    private static final SoundType DRIED_GHAST_SOUNDS = new SoundType(1, 1,
            sound("break"), sound("step"), sound("place"), SoundEvents.EMPTY, sound("fall"));
    public static final DriedGhastBlock DRIED_GHAST = BlockRegistration.withItem("dried_ghast",
            new DriedGhastBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .instabreak().noOcclusion().sound(DRIED_GHAST_SOUNDS)));
    public static final Item DRIED_GHAST_ITEM = DRIED_GHAST.asItem();

    private ReduxBlocks() {
    }

    private static SoundEvent sound(String action) {
        var id = MinecraftRedux.id("block.dried_ghast." + action);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
        // Class initialization registers the declarations before worldgen uses them.
    }
}
