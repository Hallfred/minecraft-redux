package com.haugen.redux.content.drop;

import com.haugen.redux.block.DryGrassBlock;
import com.haugen.redux.block.CreakingHeartBlock;
import com.haugen.redux.block.ResinClumpBlock;
import com.haugen.redux.block.ShelfMushroomBlock;
import com.haugen.redux.block.SulfurSpikeBlock;
import com.haugen.redux.block.StrawBedBlock;
import com.haugen.redux.registry.BlockRegistration;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import java.util.List;
import java.util.Map;

public final class DropBlocks {
    public static final Block PALE_MOSS = BlockRegistration.withItem("pale_moss_block",
            new PaleMoss(copy(Blocks.MOSS_BLOCK)));
    public static final Block PALE_MOSS_CARPET = BlockRegistration.withItem("pale_moss_carpet",
            new CarpetBlock(copy(Blocks.MOSS_CARPET)));
    public static final Block PALE_HANGING_MOSS = BlockRegistration.withItem("pale_hanging_moss",
            new HangingMoss(copy(Blocks.HANGING_ROOTS)));
    public static final Block CLOSED_EYEBLOSSOM = BlockRegistration.withItem("closed_eyeblossom",
            new Eyeblossom(copy(Blocks.OXEYE_DAISY).randomTicks()));
    public static final Block OPEN_EYEBLOSSOM = BlockRegistration.withItem("open_eyeblossom",
            new Eyeblossom(copy(Blocks.OXEYE_DAISY).randomTicks().lightLevel(state -> 2)));
    public static final Block CREAKING_HEART = BlockRegistration.withItem("creaking_heart",
            new CreakingHeartBlock(copy(Blocks.OAK_LOG).lightLevel(state -> state.getValue(CreakingHeartBlock.ACTIVE) ? 4 : 0)));
    public static final ResinClumpBlock RESIN_CLUMP = BlockRegistration.withItem("resin_clump",
            new ResinClumpBlock(copy(Blocks.GLOW_LICHEN).lightLevel(state -> 0)));
    public static final Block RESIN_BLOCK = BlockRegistration.withItem("resin_block", new Block(copy(Blocks.HONEYCOMB_BLOCK)));

    public static final Block BUSH = BlockRegistration.withItem("bush", new GroundPlant(copy(Blocks.FERN)));
    public static final Block FIREFLY_BUSH = BlockRegistration.withItem("firefly_bush",
            new FireflyBush(copy(Blocks.FERN).lightLevel(state -> 2)));
    public static final Block WILDFLOWERS = BlockRegistration.withItem("wildflowers",
            new PinkPetalsBlock(copy(Blocks.PINK_PETALS)));
    public static final Block CACTUS_FLOWER = BlockRegistration.withItem("cactus_flower",
            new CactusFlower(copy(Blocks.ALLIUM)));
    public static final Block SHORT_DRY_GRASS = BlockRegistration.withItem("short_dry_grass",
            new SpringDryGrass(copy(Blocks.SHORT_GRASS)));
    public static final Block TALL_DRY_GRASS = BlockRegistration.withItem("tall_dry_grass",
            new SpringDryGrass(copy(Blocks.SHORT_GRASS)));

    public static final Block POTENT_SULFUR = BlockRegistration.withItem("potent_sulfur",
            new PotentSulfur(copy(Blocks.MAGMA_BLOCK)));
    public static final Block SULFUR_SPIKE = BlockRegistration.withItem("sulfur_spike",
            new SulfurSpikeBlock(copy(Blocks.POINTED_DRIPSTONE).randomTicks().offsetType(BlockBehaviour.OffsetType.NONE)));
    public static final Block RED_SHRUB = BlockRegistration.withItem("red_shrub", new GroundPlant(copy(Blocks.FERN)));
    public static final Block RED_POPLAR_LEAVES = poplarLeaves("red");
    public static final Block ORANGE_POPLAR_LEAVES = poplarLeaves("orange");
    public static final Block YELLOW_POPLAR_LEAVES = poplarLeaves("yellow");
    public static final Map<Block, Integer> POPLAR_FOLIAGE = Map.of(
            RED_POPLAR_LEAVES, 0xAB523A, ORANGE_POPLAR_LEAVES, 0xCD7735, YELLOW_POPLAR_LEAVES, 0xD5AC49);
    public static final Block SHELF_MUSHROOM = BlockRegistration.withItem("shelf_mushroom",
            new ShelfMushroomBlock(copy(Blocks.BROWN_MUSHROOM).noCollission()));
    public static final Block STRAW_BED = BlockRegistration.withItem("straw_bed", new StrawBedBlock(copy(Blocks.YELLOW_BED)
            .strength(0.2F).sound(net.minecraft.world.level.block.SoundType.GRASS)));

    public static final List<Block> CROSS_MODELS = List.of(PALE_HANGING_MOSS, CLOSED_EYEBLOSSOM, OPEN_EYEBLOSSOM,
            BUSH, FIREFLY_BUSH, CACTUS_FLOWER, SHORT_DRY_GRASS, TALL_DRY_GRASS, RED_SHRUB);
    public static final List<Block> NATURAL_BLOCKS = List.of(PALE_MOSS, PALE_MOSS_CARPET, PALE_HANGING_MOSS,
            CLOSED_EYEBLOSSOM, OPEN_EYEBLOSSOM, BUSH, FIREFLY_BUSH, WILDFLOWERS, CACTUS_FLOWER,
            SHORT_DRY_GRASS, TALL_DRY_GRASS, POTENT_SULFUR, RED_SHRUB, CREAKING_HEART, RESIN_CLUMP, RESIN_BLOCK,
            SHELF_MUSHROOM, SULFUR_SPIKE);

    private DropBlocks() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS)
                .register(entries -> {
                    NATURAL_BLOCKS.forEach(entries::accept);
                    List.of(RED_POPLAR_LEAVES, ORANGE_POPLAR_LEAVES, YELLOW_POPLAR_LEAVES).forEach(entries::accept);
                });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> entries.accept(STRAW_BED));
        CROSS_MODELS.forEach(plant -> CompostingChanceRegistry.INSTANCE.add(plant, 0.65F));
        CompostingChanceRegistry.INSTANCE.add(WILDFLOWERS, 0.65F);
        CompostingChanceRegistry.INSTANCE.add(SHELF_MUSHROOM, 0.65F);
        POPLAR_FOLIAGE.keySet().forEach(leaf -> {
            CompostingChanceRegistry.INSTANCE.add(leaf, 0.3F);
            net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance().add(leaf, 30, 60);
        });
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (source.isBuiltin() && key.equals(BuiltInLootTables.RUINED_PORTAL)) {
                table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(0.25F))
                        .add(LootItem.lootTableItem(Items.LODESTONE)));
            }
        });
    }

    private static BlockBehaviour.Properties copy(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block);
    }

    private static Block poplarLeaves(String color) {
        return BlockRegistration.withItem(color + "_poplar_leaves", new LeavesBlock(copy(Blocks.BIRCH_LEAVES)));
    }

    private static final class PaleMoss extends Block implements BonemealableBlock {
        PaleMoss(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<PaleMoss> codec() {
            return simpleCodec(PaleMoss::new);
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return level.isEmptyBlock(pos.above());
        }

        @Override
        public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return true;
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            for (int attempt = 0; attempt < 18; attempt++) {
                BlockPos target = pos.offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
                if (!level.isEmptyBlock(target.above())) continue;
                BlockState ground = level.getBlockState(target);
                if (ground.is(net.minecraft.tags.BlockTags.MOSS_REPLACEABLE)) level.setBlockAndUpdate(target, state);
                else if (!ground.is(this)) continue;
                if (random.nextInt(4) == 0) level.setBlockAndUpdate(target.above(), PALE_MOSS_CARPET.defaultBlockState());
            }
        }
    }

    private static class GroundPlant extends BushBlock {
        GroundPlant(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(GroundPlant::new);
        }
    }

    private static final class Eyeblossom extends GroundPlant {
        Eyeblossom(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<Eyeblossom> codec() {
            return simpleCodec(Eyeblossom::new);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.dimensionType().hasFixedTime()) {
                Block form = level.isNight() ? OPEN_EYEBLOSSOM : CLOSED_EYEBLOSSOM;
                if (!state.is(form)) level.setBlockAndUpdate(pos, form.defaultBlockState());
            }
        }
    }

    private static final class HangingMoss extends GroundPlant {
        HangingMoss(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<HangingMoss> codec() {
            return simpleCodec(HangingMoss::new);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockPos above = pos.above();
            BlockState support = level.getBlockState(above);
            return support.is(this) || support.isFaceSturdy(level, above, Direction.DOWN)
                    || support.is(net.minecraft.tags.BlockTags.LEAVES);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                         LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
            return direction == Direction.UP && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
        }
    }

    private static final class FireflyBush extends GroundPlant {
        FireflyBush(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<FireflyBush> codec() {
            return simpleCodec(FireflyBush::new);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (level.getSkyDarken() < 10 || random.nextInt(3) != 0) return;
            level.addParticle(ParticleTypes.GLOW, pos.getX() - 0.5 + random.nextDouble() * 2,
                    pos.getY() + 0.35 + random.nextDouble(), pos.getZ() - 0.5 + random.nextDouble() * 2,
                    0, 0.01, 0);
        }
    }

    private static final class CactusFlower extends GroundPlant {
        CactusFlower(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<CactusFlower> codec() {
            return simpleCodec(CactusFlower::new);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(Blocks.CACTUS);
        }
    }

    private static final class SpringDryGrass extends DryGrassBlock implements BonemealableBlock {
        SpringDryGrass(Properties properties) {
            super(properties);
        }

        @Override
        public MapCodec<DryGrassBlock> codec() {
            return simpleCodec(SpringDryGrass::new);
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return true;
        }

        @Override
        public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return true;
        }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            if (state.is(SHORT_DRY_GRASS)) {
                level.setBlockAndUpdate(pos, TALL_DRY_GRASS.defaultBlockState());
                return;
            }
            BlockState grass = SHORT_DRY_GRASS.defaultBlockState();
            for (int attempt = 0; attempt < 8; attempt++) {
                BlockPos target = pos.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
                if (level.isEmptyBlock(target) && grass.canSurvive(level, target)) {
                    level.setBlockAndUpdate(target, grass);
                    return;
                }
            }
        }
    }

    private static final class PotentSulfur extends Block {
        PotentSulfur(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<PotentSulfur> codec() {
            return simpleCodec(PotentSulfur::new);
        }

        private static int waterDepth(Level level, BlockPos pos) {
            int depth = 0;
            while (depth < 5 && level.getBlockState(pos.above(depth + 1)).is(Blocks.WATER)
                    && level.getFluidState(pos.above(depth + 1)).isSource()) depth++;
            return depth > 4 ? 0 : depth;
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
            if (!level.isClientSide) level.scheduleTick(pos, this, 10);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int depth = waterDepth(level, pos);
            if (depth == 0) {
                if (level.getBlockState(pos.above()).is(Blocks.WATER)) level.scheduleTick(pos, this, 100);
                return;
            }
            BlockPos surface = pos.above(depth + 1);
            boolean lava = level.getBlockState(pos.below()).is(Blocks.LAVA);
            level.scheduleTick(pos, this, lava ? 10 : 70 + random.nextInt(80));
            level.sendParticles(ParticleTypes.CLOUD, surface.getX() + 0.5, surface.getY(),
                    surface.getZ() + 0.5, 10, 0.8, 0.15, 0.8, 0.01);
            boolean heated = lava || level.getBlockState(pos.below()).is(Blocks.MAGMA_BLOCK);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(surface).inflate(2, 1, 2))) {
                if (entity.isSpectator()) continue;
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
                if (heated && entity.distanceToSqr(surface.getX() + 0.5, entity.getY(), surface.getZ() + 0.5) < 2) {
                    entity.push(0, 0.85, 0);
                    entity.hurtMarked = true;
                }
            }
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                         LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
            if (direction == Direction.UP || direction == Direction.DOWN) level.scheduleTick(pos, this, 10);
            return state;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            int depth = waterDepth(level, pos);
            if (depth == 0) return;
            level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, pos.getX() + random.nextDouble(),
                    pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0.1, 0);
        }
    }
}
