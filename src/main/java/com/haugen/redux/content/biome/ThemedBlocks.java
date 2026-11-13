package com.haugen.redux.content.biome;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.BlockRegistration;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
    public static final Block LUMINOUS_MOSS = add("luminous_moss", new NocturnalPlants.Moss(copy(Blocks.MOSS_BLOCK).randomTicks()
            .lightLevel(state -> state.getValue(NocturnalPlants.LIT) ? 4 : 0)));
    public static final Block ASH = add("ash", new Ash());
    public static final Block CHARRED_WOOD = add("charred_wood", new RotatedPillarBlock(copy(Blocks.SPRUCE_LOG).strength(50.0F, 1200.0F).requiresCorrectToolForDrops()) {});
    public static final Block MARBLE = material("marble", com.haugen.redux.content.stone.StoneContent.MARBLE.base());
    public static final Block SPRING_LIMESTONE = add("spring_limestone", new Block(copy(Blocks.CALCITE)));
    public static final Block BLUE_GROTTO_FLOWER = add("blue_grotto_flower", new GrottoFlower(copy(Blocks.BLUE_ORCHID).lightLevel(state -> 4)));
    public static final Block PEAT_MUD = add("peat_mud", new Block(copy(Blocks.MUD).speedFactor(0.45F)));
    public static final Block MARBLE_BRICKS = material("marble_bricks", com.haugen.redux.content.stone.StoneContent.MARBLE_BRICKS.base());
    public static final Block MARBLE_PILLAR = material("marble_pillar", com.haugen.redux.content.stone.StoneContent.MARBLE_PILLAR);
    public static final Block PEAT_FARMLAND = add("peat_farmland", new FarmBlock(copy(Blocks.FARMLAND).randomTicks()) {
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            super.randomTick(state, level, pos, random);
            if (level.getBlockState(pos).is(this) && state.getValue(FarmBlock.MOISTURE) > 0) {
                BlockPos cropPos = pos.above();
                BlockState crop = level.getBlockState(cropPos);
                if (crop.getBlock() instanceof CropBlock && crop.isRandomlyTicking()) {
                    crop.randomTick(level, cropPos, random);
                    // Two extra growth opportunities, still respecting crop light and moisture rules.
                    level.getBlockState(cropPos).randomTick(level, cropPos, random);
                }
            }
        }
    });
    public static final Block FULGURITE = add("fulgurite", new TransparentBlock(copy(Blocks.GLASS).strength(1.5F).lightLevel(state -> 3)));
    public static final Block STEAM_VENT = add("steam_vent", new Block(copy(Blocks.MAGMA_BLOCK).lightLevel(state -> 6)) {
        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            launch(entity);
        }
        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.12, 0);
        }
    });
    public static final Item PETRIFIED_SHARD = Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("petrified_shard"), new Item(new Item.Properties()));

    private static BlockBehaviour.Properties copy(Block block) { return BlockBehaviour.Properties.ofFullCopy(block); }
    private static Block material(String name, Block block) { ALL.put(name, block); return block; }
    private static Block add(String name, Block block) {
        ALL.put(name, block);
        return BlockRegistration.withItem(name, block);
    }
    public static void launch(Entity entity) {
        if (!entity.isShiftKeyDown()) {
            entity.setDeltaMovement(entity.getDeltaMovement().x, Math.max(0.85, entity.getDeltaMovement().y), entity.getDeltaMovement().z);
            entity.fallDistance = 0;
            entity.hasImpulse = true;
        }
    }
    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> ALL.values().forEach(entries::accept));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(PETRIFIED_SHARD));
    }

    private static class Ash extends SnowLayerBlock {
        Ash() { super(copy(Blocks.SNOW)); }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            // Ash persists in sunlight instead of inheriting snow's melting behavior.
        }
    }
    private static class GrottoFlower extends BushBlock {
        GrottoFlower(Properties properties) { super(properties); }
        @Override protected com.mojang.serialization.MapCodec<? extends BushBlock> codec() { return simpleCodec(GrottoFlower::new); }
        @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(MARBLE) || state.is(Blocks.CALCITE) || super.mayPlaceOn(state, level, pos);
        }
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
