package com.haugen.redux.content.biome;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.BlockRegistration;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Biome materials and building blocks backed by the supplied texture set. */
public final class ThemedBlocks {
    public static final Map<String, Block> ALL = new LinkedHashMap<>();
    public static final Block SCREE = add("scree", new Block(copy(Blocks.PACKED_MUD)));
    public static final Block SILVER_FIR_LOG = add("silver_fir_log", new RotatedPillarBlock(copy(Blocks.SPRUCE_LOG)));
    public static final Block SILVER_FIR_LEAVES = add("silver_fir_leaves", new LeavesBlock(copy(Blocks.SPRUCE_LEAVES)));
    public static final Block SILVER_FIR_SAPLING = add("silver_fir_sapling", new SaplingBlock(
            new TreeGrower("minecraft-redux:silver_fir", Optional.empty(),
                    Optional.of(com.haugen.redux.datagen.ReduxConfiguredFeatures.registerKey("silver_fir_tree")), Optional.empty()), copy(Blocks.SPRUCE_SAPLING)));
    public static final Block ANCIENT_LOG = add("ancient_log", new RotatedPillarBlock(copy(Blocks.DARK_OAK_LOG).strength(-1.0F, 3600000.0F)));
    public static final Block LUMINOUS_MOSS = add("luminous_moss", new NocturnalPlants.Moss(copy(Blocks.MOSS_BLOCK).randomTicks()
            .lightLevel(state -> state.getValue(NocturnalPlants.LIT) ? 4 : 0)));
    public static final Block MEGA_FERN = add("mega_fern", new NocturnalPlants.Fern(copy(Blocks.LARGE_FERN).randomTicks()
            .lightLevel(state -> state.getValue(NocturnalPlants.LIT) ? 4 : 0)));
    public static final Block ASH = add("ash", new Ash(false));
    public static final Block HOT_ASH = add("hot_ash", new Ash(true));
    public static final Block CHARRED_WOOD = add("charred_wood", new RotatedPillarBlock(copy(Blocks.SPRUCE_LOG)
            .strength(50.0F, 1200.0F).requiresCorrectToolForDrops()) {
        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(5) == 0) level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    pos.getX() + random.nextDouble(), pos.getY() + 1, pos.getZ() + random.nextDouble(), 0, 0.025, 0);
        }
    });
    public static final Block MARBLE = add("marble", new Block(copy(Blocks.CALCITE).strength(2.0F, 6.0F)));
    public static final Block MARBLE_GRASS = add("marble_grass", new MarbleGrass(copy(Blocks.GRASS_BLOCK)));
    public static final Block SPRING_LIMESTONE = add("spring_limestone", new Block(copy(Blocks.CALCITE)));
    public static final Block BLUE_GROTTO_FLOWER = add("blue_grotto_flower", new GrottoFlower(copy(Blocks.BLUE_ORCHID).lightLevel(state -> 4)));
    public static final Block PEAT_MUD = add("peat_mud", new Block(copy(Blocks.MUD).speedFactor(0.45F)));
    public static final Block ANCIENT_LEAVES = add("ancient_leaves", new LeavesBlock(copy(Blocks.DARK_OAK_LEAVES)));
    public static final Block MARBLE_BRICKS = add("marble_bricks", new Block(copy(Blocks.STONE_BRICKS)));
    public static final Block MARBLE_PILLAR = add("marble_pillar", new RotatedPillarBlock(copy(Blocks.QUARTZ_PILLAR)));
    public static final Block MOSSY_PEAT = add("mossy_peat", new Block(copy(Blocks.MUD).speedFactor(0.45F)));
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
        FlammableBlockRegistry.getDefaultInstance().add(SILVER_FIR_LOG, 5, 5);
        FlammableBlockRegistry.getDefaultInstance().add(SILVER_FIR_LEAVES, 30, 60);
    }

    private static class Ash extends SnowLayerBlock {
        private final boolean hot;
        Ash(boolean hot) { super(copy(Blocks.SNOW).randomTicks()); this.hot = hot; }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            // Ash does not melt in sunlight. Hot pockets gradually cool into ordinary ash.
            if (hot && random.nextInt(8) == 0) level.setBlock(pos, ASH.defaultBlockState()
                    .setValue(BlockStateProperties.LAYERS, state.getValue(BlockStateProperties.LAYERS)), Block.UPDATE_ALL);
        }
        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (hot && !level.isClientSide && entity instanceof LivingEntity && !entity.fireImmune())
                entity.hurt(level.damageSources().hotFloor(), 0.5F);
        }
        @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            // A one-layer drift has no collision height, so footstep callbacks alone miss it.
            stepOn(level, pos, state, entity);
        }
        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (hot && random.nextInt(12) == 0) level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5,
                    pos.getY() + 0.2, pos.getZ() + 0.5, 0, 0.02, 0);
        }
    }
    private static class GrottoFlower extends BushBlock {
        GrottoFlower(Properties properties) { super(properties); }
        @Override protected com.mojang.serialization.MapCodec<? extends BushBlock> codec() { return simpleCodec(GrottoFlower::new); }
        @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(MARBLE) || state.is(Blocks.CALCITE) || super.mayPlaceOn(state, level, pos);
        }
    }
    private static class MarbleGrass extends SnowyDirtBlock {
        MarbleGrass(Properties properties) { super(properties); }
        @Override protected com.mojang.serialization.MapCodec<? extends SnowyDirtBlock> codec() { return simpleCodec(MarbleGrass::new); }
    }
    private ThemedBlocks() {}
}
