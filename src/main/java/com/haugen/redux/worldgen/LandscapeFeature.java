package com.haugen.redux.worldgen;

import com.haugen.redux.content.stone.StoneContent;

import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.content.drop.DropBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import static com.haugen.redux.worldgen.LandscapeNoise.*;

/** One independently reusable landform, material, plant, or landmark per configured feature. */
public final class LandscapeFeature extends Feature<LandscapeFeature.Config> {
    public enum Stage { TERRAIN, POOLS, VEGETATION }
    public enum Component implements StringRepresentable {
        TERRACES(Stage.TERRAIN),
        TERRACE_GRASS(Stage.TERRAIN),
        ICE_SCREE(Stage.TERRAIN),
        SNOW_DRIFTS(Stage.TERRAIN),
        ROLLING_LOWLANDS(Stage.TERRAIN),
        DESERT_SPIRES(Stage.TERRAIN),
        SULFUR_CRAGS(Stage.TERRAIN),
        STONE_SPIRES(Stage.TERRAIN),
        DUNES(Stage.TERRAIN),
        LOWLAND_SOIL(Stage.TERRAIN),
        WETLAND_CHANNELS(Stage.TERRAIN),
        WETLAND_MUD(Stage.TERRAIN),
        PEAT_SOIL(Stage.TERRAIN),
        FLOODWATER(Stage.TERRAIN),
        MARBLE_CLIFFS(Stage.TERRAIN),
        MARBLE_GROTTOS(Stage.TERRAIN),
        CLIFF_SOIL(Stage.TERRAIN),
        BASIN(Stage.TERRAIN),
        RED_SAND_SOIL(Stage.TERRAIN),

        PODZOL_SOIL(Stage.TERRAIN),

        PATCHY_GRASS_SOIL(Stage.TERRAIN),
        UPLIFTED_DEEPSLATE(Stage.TERRAIN),
        BASALT_OUTCROPS(Stage.TERRAIN),
        LIMESTONE_SPRING(Stage.POOLS),
        GEOTHERMAL_SPRING(Stage.POOLS),
        GEYSER_SPRING(Stage.POOLS),
        SULFUR_POOL(Stage.POOLS),
        SULFUR_SHELF_POOL(Stage.POOLS),
        CANOPY_VINES(Stage.VEGETATION),
        FLOODED_BAMBOO(Stage.VEGETATION),
        TALL_SPRUCE(Stage.VEGETATION),
        LUMINOUS_MOSS(Stage.VEGETATION),
        LICHEN_CARPET(Stage.VEGETATION),
        GROTTO_FLOWERS(Stage.VEGETATION),

        ANCIENT_OAK(Stage.VEGETATION);
        public final Stage stage;
        Component(Stage stage) { this.stage = stage; }
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
        public static final Codec<Component> CODEC = StringRepresentable.fromEnum(Component::values);
    }

    public record Config(Component component, float chance, float depth, int maxHeight) implements FeatureConfiguration {
        public Config(Component component) { this(component, 1, 2.8F, 320); }
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Component.CODEC.fieldOf("component").forGetter(Config::component),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1F).forGetter(Config::chance),
                Codec.floatRange(0, 16).optionalFieldOf("depth", 2.8F).forGetter(Config::depth),
                Codec.intRange(-64, 320).optionalFieldOf("max_height", 320).forGetter(Config::maxHeight)
        ).apply(instance, Config::new));
    }
    public LandscapeFeature() { super(Config.CODEC); }

    @Override public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        Config config = context.config();
        Component component = config.component();
        if (component.stage == Stage.TERRAIN && level instanceof net.minecraft.server.level.WorldGenRegion
                && context.chunkGenerator() instanceof net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator
                && !LandscapeTerrain.active()) return true;
        RandomSource random = context.random();
        int x0 = context.origin().getX() & ~15, z0 = context.origin().getZ() & ~15;
        LandscapeNoise noise = new LandscapeNoise(level.getSeed());
        Predicate<BlockPos> allowed = SurfaceFeatureBiomes.matching(context);
        Predicate<BlockPos> edge = component == Component.WETLAND_CHANNELS ? SurfaceFeatureBiomes.family(context) : allowed;
        int blendRadius = LandscapeHeight.blendRadius(component);
        java.util.function.ToDoubleFunction<BlockPos> edgeWeight = blendRadius == 0 ? pos -> 1
                : SurfaceFeatureBiomes.edgeWeights(edge, x0, z0, context.origin().getY(), blendRadius);
        if (component.stage == Stage.POOLS || component == Component.ANCIENT_OAK) {
            BlockPos center = groundSurface(level, x0 + 4 + random.nextInt(8), z0 + 4 + random.nextInt(8));
            if (StructureClearance.blocksOrigin(level, center) || !allowed.test(center) || random.nextFloat() >= config.chance()) return false;
            switch (component) {
                case LIMESTONE_SPRING, GEOTHERMAL_SPRING -> spring(level, center, component == Component.GEOTHERMAL_SPRING, noise, allowed);
                case GEYSER_SPRING -> {
                    if (center.getY() >= 64 && center.getY() <= 140 && natural(level.getBlockState(center.below())))
                        pool(level, center, Blocks.SMOOTH_BASALT, true, PoolShape.SPRING, noise, allowed);
                }
                case SULFUR_POOL, SULFUR_SHELF_POOL -> {
                    if (center.getY() > level.getSeaLevel() && center.getY() < level.getMaxBuildHeight() - 12)
                        pool(level, center, StoneContent.SULFUR.base(), true,
                                component == Component.SULFUR_SHELF_POOL ? PoolShape.RAISED_SHELF : PoolShape.CRAGS_BASIN,
                                noise, allowed);
                }
                case ANCIENT_OAK -> { if (!StructureClearance.blocksTreeOrigin(level, center)) AncientOakTree.place(level, center, random); }
                default -> throw new IllegalStateException("Unexpected landmark: " + component);
            }
            return true;
        }
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            // Channels and hills change the surface without updating the pre-feature
            // heightmap. Their soil and flooding passes must follow the carved floor.
            BlockPos pos = component.stage == Stage.TERRAIN
                    && component != Component.PEAT_SOIL && component != Component.WETLAND_MUD
                    && component != Component.FLOODWATER
                    ? level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR_WG, new BlockPos(x, 0, z))
                    : groundSurface(level, x, z);
            if (!allowed.test(pos) || StructureClearance.blocksOrigin(level, pos)) continue;
            if (component.stage == Stage.TERRAIN) terrain(level, pos, config, noise, edgeWeight.applyAsDouble(pos));
            else if (pos.getY() < config.maxHeight() && random.nextFloat() < config.chance())
                decorate(level, pos, component, random, noise, context.chunkGenerator());
        }
        return true;
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(BlockTags.TERRACOTTA)
                || state.is(ThemedBlocks.PEAT_MUD) || state.is(ThemedBlocks.SCREE)
                || state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)
                || state.is(Blocks.RAW_IRON_BLOCK) || state.is(Blocks.RAW_COPPER_BLOCK)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.CALCITE)
                || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
                || state.is(ThemedBlocks.MARBLE) || state.is(StoneContent.LIMESTONE.base())
                || state.is(StoneContent.SULFUR.base()) || state.is(StoneContent.CINNABAR.base())
                || state.is(Blocks.SMOOTH_QUARTZ);
    }
    private static void set(WorldGenLevel level, BlockPos pos, Block block) { level.setBlock(pos, block.defaultBlockState(), 2); }

    private static void terrain(WorldGenLevel level, BlockPos pos, Config config, LandscapeNoise noise, double edge) {
        if (!natural(level.getBlockState(pos.below()))) return;
        int x = pos.getX(), z = pos.getZ(), height = pos.getY();
        int depth = noise.depth(x, z, 2);
        Component component = config.component();
        int shaped = LandscapeHeight.target(config, x, z, height, level.getSeaLevel(), noise, edge);
        switch (component) {
            case DESERT_SPIRES, STONE_SPIRES -> {
                double uplift = LandscapeHeight.spireUplift(x, z, noise);
                int target = shaped;
                boolean desert = component == Component.DESERT_SPIRES;
                Block top = desert ? uplift > 30 ? Blocks.CALCITE : Blocks.SANDSTONE : Blocks.STONE;
                column(level, pos, target, top, desert ? Blocks.SANDSTONE : Blocks.STONE, 1, 3);
            }
            case SULFUR_CRAGS -> {
                if (height <= level.getSeaLevel()) return;
                double deposit = noise.field(x, z, 42, 153) + 0.32 * noise.field(x, z, 15, 155);
                double mineral = smooth(-0.06, 0.37, deposit) * 0.76 + noise.unit(x, z, 7, 156) * 0.24;
                Block cap = mineralCover(mineral);
                column(level, pos, shaped, cap, Blocks.TERRACOTTA, 1, 5);
                int offset = (int) Math.round(noise.field(x, z, 77, 154) * 3);
                for (int y = Math.max(level.getMinBuildHeight(), Math.min(height, shaped) - 5); y < shaped - 1; y++) {
                    var at = pos.atY(y);
                    if (!level.isOutsideBuildHeight(at) && natural(level.getBlockState(at))) {
                        int band = Math.floorMod(y + offset, 13);
                        Block material = switch (band) {
                            case 0, 1 -> Blocks.YELLOW_TERRACOTTA;
                            case 2, 3 -> Blocks.ORANGE_TERRACOTTA;
                            case 8, 9 -> Blocks.BROWN_TERRACOTTA;
                            default -> Blocks.TERRACOTTA;
                        };
                        int belowCap = shaped - y - 1;
                        double exposure = mineral - 0.085 * belowCap;
                        set(level, at, belowCap <= 4 && exposure > 0.46 ? mineralCover(exposure) : material);
                    }
                }
            }
            case DUNES -> {
                int target = shaped;
                column(level, pos, target, Blocks.SAND, Blocks.SANDSTONE, 3, 3);
            }
            case UPLIFTED_DEEPSLATE -> {
                // A coherent exposed horizon, preserving the terrain silhouette and cave ceilings.
                if (config.chance() >= 1 || noise.unit(x, z, 48, 60) < config.chance())
                    column(level, pos, height, Blocks.DEEPSLATE, Blocks.DEEPSLATE, 1, (int)config.depth() + depth);
            }
            case BASALT_OUTCROPS -> {
                if (level.getBlockState(pos.below()).is(Blocks.DEEPSLATE)
                        && noise.field(x, z, 34, 61) + noise.field(x, z, 11, 62) * 0.25 > 0.18)
                    column(level, pos, height, Blocks.SMOOTH_BASALT, Blocks.SMOOTH_BASALT, 1, 5 + depth);
            }
            case TERRACES -> {
                column(level, pos, shaped, Blocks.COARSE_DIRT, Blocks.TERRACOTTA, depth, 3 + depth);
            }
            case TERRACE_GRASS -> {
                if (noise.field(x, z, 28, 45) + noise.field(x, z, 9, 46) * 0.25 > 0.08
                        && level.getBlockState(pos.below()).is(Blocks.COARSE_DIRT)) set(level, pos.below(), Blocks.GRASS_BLOCK);
            }
            case ICE_SCREE -> column(level, pos, height, noise.field(x, z, 30, 6) > 0.1 ? Blocks.PACKED_ICE : ThemedBlocks.SCREE, ThemedBlocks.SCREE, depth + 1, 2);
            case SNOW_DRIFTS -> {
                if (noise.field(x, z, 17, 7) > -0.12 && level.isEmptyBlock(pos)) {
                    int drift = 1 + (int)(noise.unit(x, z, 12, 8) * 3);
                    for (int dy = 0; dy < drift; dy++) set(level, pos.below(dy), Blocks.POWDER_SNOW);
                }
            }
            case ROLLING_LOWLANDS -> {
                column(level, pos, shaped, Blocks.DIRT, Blocks.DIRT, 1, depth + 3);
            }
            case WETLAND_CHANNELS -> {
                int target = shaped;
                column(level, pos, target, Blocks.DIRT, Blocks.DIRT, 1, depth + 3);
            }
            case PEAT_SOIL -> {
                double patch = noise.field(x, z, 28, 49) + noise.field(x, z, 9, 50) * 0.25;
                Block cover = height > level.getSeaLevel() && patch > 0.15 ? Blocks.GRASS_BLOCK : patch < -0.1 ? Blocks.MUD : ThemedBlocks.PEAT_MUD;
                column(level, pos, height, cover, cover == Blocks.GRASS_BLOCK ? Blocks.DIRT : ThemedBlocks.PEAT_MUD, 1, depth + 3);
            }
            case WETLAND_MUD -> {
                boolean grassy = height > level.getSeaLevel() && noise.field(x, z, 28, 49) > 0.20;
                column(level, pos, height, grassy ? Blocks.GRASS_BLOCK : Blocks.MUD, Blocks.DIRT, grassy ? 1 : depth + 1, 2);
            }
            case FLOODWATER -> {
                for (int y = height; y < level.getSeaLevel(); y++) if (level.getBlockState(pos.atY(y)).canBeReplaced()) set(level, pos.atY(y), Blocks.WATER);
            }
            case MARBLE_CLIFFS -> {
                int top = shaped;
                if (height >= 60 && height < 112) {
                    double warp = noise.field(x, z, 55, 13) * 5;
                    for (int y = Math.max(level.getMinBuildHeight(), height - 8 - depth); y < top; y++) {
                        BlockPos at = pos.atY(y);
                        int band = Math.floorMod((int)Math.floor((y + warp) / 3.5), 5);
                        if (y >= height || natural(level.getBlockState(at))) set(level, at, band == 0 ? Blocks.SMOOTH_QUARTZ : band == 2 ? Blocks.CALCITE : ThemedBlocks.MARBLE);
                    }
                }
            }
            case MARBLE_GROTTOS -> {
                if (height >= 72 && height < 112 && Math.abs(noise.field(x, z, 48, 14)) < 0.18) {
                    int floor = 59 + (int)Math.floor(noise.unit(x, z, 19, 15) * 3);
                    int roof = 65 + (int)Math.floor(noise.unit(x, z, 25, 16) * 4);
                    for (int y = floor + 1; y <= roof; y++) if (natural(level.getBlockState(pos.atY(y)))) set(level, pos.atY(y), y < 63 ? Blocks.WATER : Blocks.AIR);
                    set(level, pos.atY(floor), ThemedBlocks.MARBLE);
                    if (noise.chance(x, z, 17) < 0.10) {
                        set(level, pos.atY(62), ThemedBlocks.MARBLE);
                    }
                }
            }
            case CLIFF_SOIL -> {
                if (height > level.getSeaLevel() && level.isEmptyBlock(pos)) {
                    column(level, pos, height, Blocks.STONE, Blocks.STONE, depth + 4, 0);
                    column(level, pos, height, Blocks.GRASS_BLOCK, Blocks.DIRT, 1, 1 + depth / 4);
                }
            }
            case BASIN -> {
                column(level, pos, shaped, Blocks.GRASS_BLOCK, Blocks.DIRT, 1, depth + 3);
            }
            case RED_SAND_SOIL -> column(level, pos, height, Blocks.RED_SAND, Blocks.RED_SANDSTONE, depth + 1, 3);
            case PODZOL_SOIL -> column(level, pos, height, Blocks.PODZOL, Blocks.DIRT, 1, depth + 2);
            case LOWLAND_SOIL -> column(level, pos, height, noise.field(x, z, 31, 47) > 0.32 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK, Blocks.DIRT, 1, depth + 3);
            case PATCHY_GRASS_SOIL -> column(level, pos, height, noise.field(x, z, 30, 48) > 0.38 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK, Blocks.DIRT, 1, depth + 2);
            default -> throw new IllegalStateException("Not terrain: " + component);
        }
    }

    /** Variable soil horizons stop at cave air and leave existing structures alone. */
    private static void column(WorldGenLevel level, BlockPos original, int target, Block top, Block under, int coverDepth, int subsoilDepth) {
        target = Math.clamp(target, level.getMinBuildHeight() + coverDepth + subsoilDepth, level.getMaxBuildHeight() - 2);
        for (int y = original.getY() - 1; y >= target; y--) {
            BlockPos cut = original.atY(y);
            BlockState old = level.getBlockState(cut);
            if (natural(old) || old.canBeReplaced() || old.is(Blocks.PUMPKIN) || old.is(Blocks.VINE) || old.is(BlockTags.LEAVES)) set(level, cut, Blocks.AIR);
        }
        for (int y = original.getY(); y < target; y++) {
            BlockPos fill = original.atY(y);
            if (level.getBlockState(fill).canBeReplaced()) set(level, fill, under);
        }
        boolean buildRoof = target < original.getY() && level.getBlockState(original.atY(target - 1)).canBeReplaced();
        for (int dy = 1; dy <= coverDepth + subsoilDepth; dy++) {
            BlockPos at = original.atY(target - dy);
            BlockState old = level.getBlockState(at);
            // Lowering can intersect a noise cave. Build the new soil roof instead of
            // dropping the apparent floor to the cavern below; coating unchanged ground still stops at cave air.
            if (!natural(old) && !(buildRoof && old.canBeReplaced())) break;
            set(level, at, dy <= coverDepth ? top : under);
        }
        if (target < original.getY()) {
            // Neighboring chunks can decorate this column before its terrain pass. The
            // heightmap excludes grass, so the cut above leaves its original plant intact.
            // Check bottom first so both halves of an unsupported double plant disappear.
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos plant = original.above(dy);
                BlockState state = level.getBlockState(plant);
                if ((state.getBlock() instanceof BushBlock && !state.canSurvive(level, plant))
                        || (state.is(Blocks.PUMPKIN) && !level.getBlockState(plant.below()).isFaceSturdy(level, plant.below(), Direction.UP)))
                    level.setBlock(plant, state.getFluidState().createLegacyBlock(), 2);
            }
        }
    }

    static BlockPos groundSurface(WorldGenLevel level, int x, int z) {
        // Decoration must use the updated terrain, not the pre-feature worldgen heightmap.
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        while (pos.getY() > level.getMinBuildHeight()) {
            BlockState below = level.getBlockState(pos.below());
            if (below.isAir() || below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS)
                    || below.is(BlockTags.REPLACEABLE_BY_TREES) || below.getBlock() instanceof BushBlock
                    || below.getBlock() instanceof BaseCoralPlantTypeBlock
                    || below.canBeReplaced()) pos = pos.below();
            else break;
        }
        return pos;
    }

    private static void decorate(WorldGenLevel level, BlockPos pos, Component component, RandomSource random, LandscapeNoise noise, net.minecraft.world.level.chunk.ChunkGenerator generator) {
        BlockState ground = level.getBlockState(pos.below());
        if (component == Component.GROTTO_FLOWERS) {
            int x = pos.getX(), z = pos.getZ();
            if (noise.chance(x, z, 17) < 0.10 && noise.chance(x, z, 32) >= 0.65
                    && level.getBlockState(pos.atY(62)).is(ThemedBlocks.MARBLE))
                plant(level, pos.atY(63), ThemedBlocks.BLUE_GROTTO_FLOWER);
            return;
        }
        if (component == Component.CANOPY_VINES) { canopyVines(level, pos, random); return; }
        if (component == Component.LICHEN_CARPET) {
            if (noise.field(pos.getX(), pos.getZ(), 42, 63) + noise.field(pos.getX(), pos.getZ(), 12, 64) * 0.2 > -0.12) {
                BlockState lichen = Blocks.GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.DOWN, true);
                if (level.isEmptyBlock(pos) && lichen.canSurvive(level, pos)) level.setBlock(pos, lichen, 2);
            }
            return;
        }
        if (component == Component.FLOODED_BAMBOO) {
            if (!(ground.is(ThemedBlocks.PEAT_MUD) || ground.is(Blocks.MUD) || ground.is(Blocks.GRASS_BLOCK)) || noise.field(pos.getX(), pos.getZ(), 24, 34) <= 0.05) return;
            int waterTop = pos.getY();
            while (waterTop < 70 && level.getBlockState(pos.atY(waterTop)).is(Blocks.WATER)) waterTop++;
            for (int y = pos.getY(); y < waterTop; y++) level.setBlock(pos.atY(y), Blocks.BAMBOO.defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, true).setValue(BambooStalkBlock.AGE, 1), 2);
            for (int y = waterTop, top = waterTop + 8 + random.nextInt(6); y < top; y++) {
                if (!level.isEmptyBlock(pos.atY(y))) break;
                level.setBlock(pos.atY(y), Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.LEAVES,
                        net.minecraft.world.level.block.state.properties.BambooLeaves.LARGE), 2);
            }
            return;
        }
        if ((!natural(ground) && !ground.is(ThemedBlocks.LUMINOUS_MOSS)) || !level.isEmptyBlock(pos)) return;
        switch (component) {
            case TALL_SPRUCE -> { if (!StructureClearance.blocksTreeOrigin(level, pos)) tallSpruce(level, pos, random, generator); }
            case LUMINOUS_MOSS -> {
                if (noise.field(pos.getX(), pos.getZ(), 24, 21) > -0.22) {
                    set(level, pos.below(), ThemedBlocks.LUMINOUS_MOSS);
                    com.haugen.redux.content.biome.NocturnalPlants.startWorldgenTicks(level, pos.below());
                }
            }
            default -> throw new IllegalStateException("Not vegetation: " + component);
        }
    }

    private static void plant(WorldGenLevel level, BlockPos pos, Block block) {
        if (level.isEmptyBlock(pos) && block.defaultBlockState().canSurvive(level, pos)) set(level, pos, block);
    }
    private static void canopyVines(WorldGenLevel level, BlockPos ground, RandomSource random) {
        for (int dy = 5; dy <= 30 && ground.getY() + dy < level.getMaxBuildHeight(); dy++) {
            BlockPos anchor = ground.above(dy);
            if (!level.isEmptyBlock(anchor)) continue;
            for (Direction face : Direction.Plane.HORIZONTAL) {
                BlockPos support = anchor.relative(face);
                BlockState tree = level.getBlockState(support);
                if ((!tree.is(BlockTags.LEAVES) && !tree.is(BlockTags.LOGS))
                        || !VineBlock.isAcceptableNeighbour(level, support, face)) continue;
                BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(face), true);
                int length = 2 + random.nextInt(4);
                for (int down = 0; down < length && anchor.getY() - down > ground.getY(); down++) {
                    BlockPos at = anchor.below(down);
                    if (!level.isEmptyBlock(at) || !vine.canSurvive(level, at)) break;
                    level.setBlock(at, vine, 2);
                }
                return;
            }
        }
    }
    /** Reuse the taiga's tall spruce, keeping alpine density and elevation limits. */
    private static boolean tallSpruce(WorldGenLevel level, BlockPos pos, RandomSource random,
                                     net.minecraft.world.level.chunk.ChunkGenerator generator) {
        return level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getHolderOrThrow(ReduxConfiguredFeatures.key("mountains/emerald/trees/tall/spruce_tall"))
                .value().place(level, generator, random, pos);
    }
    private static void spring(WorldGenLevel level, BlockPos pos, boolean geothermal, LandscapeNoise noise, Predicate<BlockPos> allowed) {
        if (pos.getY() < 64 || pos.getY() > 110 || !natural(level.getBlockState(pos.below()))) return;
        pool(level, pos, geothermal ? Blocks.SMOOTH_BASALT : ThemedBlocks.SPRING_LIMESTONE, geothermal, PoolShape.SPRING, noise, allowed);
    }

    private static Block mineralCover(double exposure) {
        if (exposure > 0.67) return StoneContent.SULFUR.base();
        if (exposure > 0.46) return Blocks.YELLOW_TERRACOTTA;
        return exposure > 0.32 ? Blocks.ORANGE_TERRACOTTA : Blocks.TERRACOTTA;
    }

    private enum PoolShape { SPRING, CRAGS_BASIN, RAISED_SHELF }
    private record PoolColumn(BlockPos ground, double radius) {}
    private static void pool(WorldGenLevel level, BlockPos center, Block lining, boolean vent, PoolShape shape, LandscapeNoise noise,
                             Predicate<BlockPos> allowed) {
        boolean raised = shape == PoolShape.RAISED_SHELF;
        boolean crags = shape != PoolShape.SPRING;
        double width = noise.unit(center.getX(), center.getZ(), 31, 24);
        double length = noise.unit(center.getX(), center.getZ(), 29, 25);
        double radiusX = raised ? 5.6 + 2.4 * width : crags ? 8.5 + 5 * width : 3.5 + 2 * width;
        double radiusZ = raised ? 5.0 + 2.0 * length : crags ? 7 + 5 * length : 3 + 2 * length;
        double waterEdge = raised ? 0.62 : crags ? 0.76 : 0.68;
        double roughness = raised ? 0.14 : 0.20;
        var columns = new java.util.ArrayList<PoolColumn>();
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        // Validate the entire basin before writing: skipped columns can leave leaking
        // water shelves, holes in the lining, or pools cut through existing structures.
        int reach = raised ? 11 : crags ? 19 : 9;
        int relief = crags ? 10 : 3;
        for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
            int x = center.getX() + dx, z = center.getZ() + dz;
            double radius = poolRadius(x, z, center, radiusX, radiusZ, roughness, noise);
            if (radius > 1.15) continue;
            BlockPos ground = groundSurface(level, x, z);
            if (!level.ensureCanWrite(ground) || !allowed.test(ground) || StructureClearance.blocksOrigin(level, ground)
                    || Math.abs(ground.getY() - center.getY()) > relief || !level.getFluidState(ground).isEmpty()
                    || !level.getBlockState(ground).canBeReplaced()) return;
            lowest = Math.min(lowest, ground.getY());
            highest = Math.max(highest, ground.getY());
            columns.add(new PoolColumn(ground, radius));
        }
        if (columns.isEmpty() || highest - lowest > relief || lowest < level.getMinBuildHeight() + 6) return;
        int waterY = raised ? highest + 4 + (int)(width * 4) : lowest - 1;
        if (waterY >= level.getMaxBuildHeight() - 2) return;
        for (var column : columns) {
            BlockPos ground = column.ground();
            for (int y = ground.getY() - 1; y >= lowest - 5; y--)
                if (!natural(level.getBlockState(ground.atY(y)))) return;
            if (raised) for (int y = ground.getY(); y <= waterY + 1; y++)
                if (!level.isEmptyBlock(ground.atY(y))) return;
        }
        for (var column : columns) {
            BlockPos ground = column.ground();
            int x = ground.getX(), z = ground.getZ();
            double radius = column.radius();
            if (radius < waterEdge) {
                int depth = 1 + (int)Math.round((1 - radius / waterEdge) * 2);
                int floorY = waterY - depth;
                if (raised) raisePoolShelf(level, ground, floorY + 1, lining, noise);
                for (int y = floorY - 1; y <= Math.max(ground.getY(), waterY); y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (y <= floorY) set(level, at, lining);
                    else if (y <= waterY) set(level, at, Blocks.WATER);
                    else if (natural(level.getBlockState(at)) || level.getBlockState(at).canBeReplaced()) set(level, at, Blocks.AIR);
                }
                if (vent && x == center.getX() && z == center.getZ()) {
                    BlockPos ventPos = new BlockPos(x, floorY, z);
                    set(level, ventPos.below(), Blocks.MAGMA_BLOCK);
                    set(level, ventPos, DropBlocks.POTENT_SULFUR);
                    level.scheduleTick(ventPos, DropBlocks.POTENT_SULFUR, 1);
                }
            } else {
                // Low banks gradually rejoin the original slope instead of forming a flat circular rim.
                int top = (int)Math.round(mix(waterY + 1, ground.getY(), smooth(raised ? 0.77 : waterEdge, 1.15, radius)));
                if (raised) {
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        var neighbor = ground.relative(side);
                        if (poolRadius(neighbor.getX(), neighbor.getZ(), center, radiusX, radiusZ, roughness, noise) < waterEdge) {
                            top = waterY + 1;
                            break;
                        }
                    }
                    if (top > ground.getY()) raisePoolShelf(level, ground, top, radius < 0.92 ? lining
                            : mineralCover(noise.unit(x, z, 9, 156)), noise);
                    continue;
                }
                Block bank = crags
                        ? radius < 0.94 ? lining : radius < 1.04 ? Blocks.YELLOW_TERRACOTTA : Blocks.ORANGE_TERRACOTTA
                        : vent && lining == Blocks.CALCITE
                        ? radius < 0.85 ? Blocks.YELLOW_TERRACOTTA : radius < 1.0 ? Blocks.ORANGE_TERRACOTTA : Blocks.CALCITE : lining;
                column(level, ground, top, bank, crags ? Blocks.TERRACOTTA : Blocks.DIRT, 1 + noise.depth(x, z, 28) / 2, 2);
            }
        }
    }

    private static double poolRadius(int x, int z, BlockPos center, double radiusX, double radiusZ, double roughness,
                                     LandscapeNoise noise) {
        return Math.hypot((x - center.getX()) / radiusX, (z - center.getZ()) / radiusZ)
                + roughness * noise.field(x, z, 8, 26);
    }

    private static void raisePoolShelf(WorldGenLevel level, BlockPos ground, int top, Block cap, LandscapeNoise noise) {
        column(level, ground, top, cap, Blocks.TERRACOTTA, 1, 2);
        int offset = (int)Math.round(noise.field(ground.getX(), ground.getZ(), 20, 157) * 2);
        for (int y = ground.getY(); y < top - 1; y++) {
            int stripe = Math.floorMod(y + offset, 9);
            Block rock = stripe < 2 ? Blocks.ORANGE_TERRACOTTA : stripe < 4 ? Blocks.YELLOW_TERRACOTTA
                    : StoneContent.SULFUR.base();
            set(level, ground.atY(y), rock);
        }
    }
}
