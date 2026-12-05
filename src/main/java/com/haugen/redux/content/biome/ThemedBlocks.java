package com.haugen.redux.content.biome;

import com.haugen.redux.registry.BlockRegistration;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/** Biome materials and building blocks backed by the supplied texture set. */
public final class ThemedBlocks {
    public static final Map<String, Block> ALL = new LinkedHashMap<>();
    public static final Block SCREE = add("scree", new Block(copy(Blocks.PACKED_MUD)));
    public static final Block YELLOW_MOSS = add("yellow_moss", new Block(copy(Blocks.MOSS_BLOCK)));
    public static final Block ORANGE_MOSS = add("orange_moss", new Block(copy(Blocks.MOSS_BLOCK)));
    public static final Block RED_MOSS = add("red_moss", new Block(copy(Blocks.MOSS_BLOCK)));
    public static final Block YELLOW_SHRUB = add("yellow_shrub", new TundraShrub(copy(Blocks.DEAD_BUSH), 6));
    public static final Block ORANGE_SHRUB = add("orange_shrub", new TundraShrub(copy(Blocks.DEAD_BUSH), 9));
    public static final Block STUNTED_RED_SHRUB = add("stunted_red_shrub", new TundraShrub(copy(Blocks.DEAD_BUSH), 4));
    public static final Block SMOOTH_BASALT_IRON_ORE = add("smooth_basalt_iron_ore", new Block(copy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final Block LUMINOUS_MOSS = add("luminous_moss", new Block(copy(Blocks.MOSS_BLOCK)));
    public static final Block MARBLE = material("marble", com.haugen.redux.content.stone.StoneContent.MARBLE.base());
    public static final Block PEAT_MUD = add("peat_mud", new Block(copy(Blocks.MUD).speedFactor(0.45F)));
    public static final Block SCARLET_CORAL = add("scarlet_coral", new BaseCoralFanBlock(copy(Blocks.FIRE_CORAL_FAN)));
    public static final Block MARBLE_BRICKS = material("marble_bricks", com.haugen.redux.content.stone.StoneContent.MARBLE_BRICKS.base());
    public static final Block MARBLE_PILLAR = material("marble_pillar", com.haugen.redux.content.stone.StoneContent.MARBLE_PILLAR);

    private static BlockBehaviour.Properties copy(Block block) { return BlockBehaviour.Properties.ofFullCopy(block); }
    private static Block material(String name, Block block) { ALL.put(name, block); return block; }
    private static Block add(String name, Block block) {
        ALL.put(name, block);
        return BlockRegistration.withItem(name, block);
    }
    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> ALL.values().forEach(entries::accept));
    }

    private static class TundraShrub extends BushBlock {
        private final net.minecraft.world.phys.shapes.VoxelShape shape;
        TundraShrub(Properties properties, int height) {
            super(properties);
            shape = Block.box(2, 0, 2, 14, height, 14);
        }
        @Override protected com.mojang.serialization.MapCodec<? extends BushBlock> codec() {
            return simpleCodec(properties -> new TundraShrub(properties, 6));
        }
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, BlockGetter level,
                BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) { return shape; }
        @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(YELLOW_MOSS) || state.is(ORANGE_MOSS) || state.is(RED_MOSS)
                    || state.is(Blocks.DEEPSLATE) || state.is(Blocks.SMOOTH_BASALT)
                    || state.is(SMOOTH_BASALT_IRON_ORE) || super.mayPlaceOn(state, level, pos);
        }
    }
    private ThemedBlocks() {}
}
