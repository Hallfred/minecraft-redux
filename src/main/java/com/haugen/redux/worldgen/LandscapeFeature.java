package com.haugen.redux.worldgen;

import com.haugen.redux.content.stone.StoneContent;

import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.content.plant.BiomePlants;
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
        GENTLE_HILLS(Stage.TERRAIN),
        DESERT_SPIRES(Stage.TERRAIN),
        STONE_SPIRES(Stage.TERRAIN),
        WINDSWEPT_SPIRES(Stage.TERRAIN),
        DUNES(Stage.TERRAIN),
        PALE_CLAY_SOIL(Stage.TERRAIN),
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
        BADLANDS_SOIL(Stage.TERRAIN),
        PODZOL_SOIL(Stage.TERRAIN),
        COARSE_DIRT_SOIL(Stage.TERRAIN),
        PATCHY_GRASS_SOIL(Stage.TERRAIN),
        UPLIFTED_DEEPSLATE(Stage.TERRAIN),
        BASALT_OUTCROPS(Stage.TERRAIN),
        LIMESTONE_SPRING(Stage.POOLS),
        GEOTHERMAL_SPRING(Stage.POOLS),
        GEYSER_SPRING(Stage.POOLS),
        BROAD_CLAY_SPRING(Stage.POOLS),
        CANOPY_VINES(Stage.VEGETATION),
        FLOODED_BAMBOO(Stage.VEGETATION),
        TALL_SPRUCE(Stage.VEGETATION),
        LUMINOUS_MOSS(Stage.VEGETATION),
        LICHEN_CARPET(Stage.VEGETATION),
        LAVENDER(Stage.VEGETATION),
        GROTTO_FLOWERS(Stage.VEGETATION),
        CHARRED_TRUNKS(Stage.VEGETATION),
        ASH_LAYERS(Stage.VEGETATION),
        PETRIFIED_TRUNKS(Stage.VEGETATION),
        ASH_PATCHES(Stage.VEGETATION),
        ANCIENT_OAK(Stage.VEGETATION),
        EXPOSED_FOSSIL(Stage.VEGETATION),
        WATERSIDE_TREES(Stage.VEGETATION),
        DRY_CLEARINGS(Stage.VEGETATION),
        CLEARING_BOULDERS(Stage.VEGETATION),
        SHRUB_SWATHS(Stage.VEGETATION),
        CLEARING_GOLDEN_GRASS(Stage.VEGETATION),
        SHRUB_LAVENDER(Stage.VEGETATION);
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
        switch (component) {
            case WATERSIDE_TREES, DRY_CLEARINGS, CLEARING_BOULDERS, SHRUB_SWATHS,
                    CLEARING_GOLDEN_GRASS, SHRUB_LAVENDER -> { return ShrublandFeatures.place(context, allowed); }
            default -> { }
        }
        Predicate<BlockPos> edge = component == Component.WETLAND_CHANNELS ? SurfaceFeatureBiomes.family(context) : allowed;
        int blendRadius = switch (component) {
            case WETLAND_CHANNELS -> 48;
            case GENTLE_HILLS -> 24;
            case DESERT_SPIRES, STONE_SPIRES, WINDSWEPT_SPIRES, DUNES -> 32;
            case TERRACES, ROLLING_LOWLANDS, MARBLE_CLIFFS, BASIN -> 12;
            default -> 0;
        };
        java.util.function.ToDoubleFunction<BlockPos> edgeWeight = blendRadius == 0 ? pos -> 1
                : SurfaceFeatureBiomes.edgeWeights(edge, x0, z0, context.origin().getY(), blendRadius);
        if (component.stage == Stage.POOLS || component == Component.ANCIENT_OAK || component == Component.EXPOSED_FOSSIL) {
            boolean broadSpring = component == Component.BROAD_CLAY_SPRING;
            BlockPos center = groundSurface(level, x0 + (broadSpring ? 7 + random.nextInt(2) : 4 + random.nextInt(8)),
                    z0 + (broadSpring ? 7 + random.nextInt(2) : 4 + random.nextInt(8)));
            if (StructureClearance.blocksOrigin(level, center) || !allowed.test(center) || random.nextFloat() >= config.chance()) return false;
            switch (component) {
                case LIMESTONE_SPRING, GEOTHERMAL_SPRING -> spring(level, center, component == Component.GEOTHERMAL_SPRING, noise, allowed);
                case GEYSER_SPRING -> {
                    if (center.getY() >= 64 && center.getY() <= 140 && natural(level.getBlockState(center.below())))
                        pool(level, center, Blocks.CALCITE, true, noise, allowed, false);
                }
                case BROAD_CLAY_SPRING -> {
                    if (center.getY() >= 64 && center.getY() <= 140 && natural(level.getBlockState(center.below())))
                        pool(level, center, Blocks.CLAY, false, noise, allowed, true);
                }
                case ANCIENT_OAK -> { if (!StructureClearance.blocksTreeOrigin(level, center)) ancientTree(level, center, random); }
                case EXPOSED_FOSSIL -> fossil(level, center);
                default -> throw new IllegalStateException("Unexpected landmark: " + component);
            }
            return true;
        }
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            // Channels and hills change the surface without updating the pre-feature
            // heightmap. Their soil and flooding passes must follow the carved floor.
            BlockPos pos = component.stage == Stage.TERRAIN && component != Component.PALE_CLAY_SOIL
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
                || state.is(Blocks.SMOOTH_QUARTZ);
    }
    private static void set(WorldGenLevel level, BlockPos pos, Block block) { level.setBlock(pos, block.defaultBlockState(), 2); }

    private static void terrain(WorldGenLevel level, BlockPos pos, Config config, LandscapeNoise noise, double edge) {
        if (!natural(level.getBlockState(pos.below()))) return;
        int x = pos.getX(), z = pos.getZ(), height = pos.getY();
        int depth = noise.depth(x, z, 2);
        Component component = config.component();
        switch (component) {
            case DESERT_SPIRES, STONE_SPIRES, WINDSWEPT_SPIRES -> {
                double uplift = 0;
                int cellX = Math.floorDiv(x, 48), cellZ = Math.floorDiv(z, 48);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    int cx = cellX + dx, cz = cellZ + dz;
                    double centerX = cx * 48.0 + 10 + noise.chance(cx, cz, 80) * 28;
                    double centerZ = cz * 48.0 + 10 + noise.chance(cx, cz, 81) * 28;
                    double radius = 17 + noise.chance(cx, cz, 82) * 8;
                    double profile = 1 - smooth(0, radius, Math.hypot(x - centerX, z - centerZ));
                    uplift = Math.max(uplift, profile * profile * (28 + noise.chance(cx, cz, 83) * 24));
                }
                int target = (int) Math.round(height + uplift * edge * smooth(62, 78, height));
                boolean desert = component == Component.DESERT_SPIRES, grassy = component == Component.WINDSWEPT_SPIRES;
                Block top = desert ? uplift > 30 ? Blocks.CALCITE : Blocks.SANDSTONE : grassy ? Blocks.GRASS_BLOCK : Blocks.STONE;
                column(level, pos, target, top, desert ? Blocks.SANDSTONE : grassy ? Blocks.DIRT : Blocks.STONE, 1, 3);
            }
            case DUNES -> {
                double wave = 0.5 + 0.5 * Math.sin((x + noise.field(x, z, 220, 86) * 24) / 34 + z / 190.0);
                int target = (int) Math.round(height + wave * wave * 12 * edge * smooth(62, 78, height));
                column(level, pos, target, Blocks.SAND, Blocks.SANDSTONE, 3, 3);
            }
            case GENTLE_HILLS -> {
                double hills = 82 + (height - 82) * 0.25 + noise.field(x, z, 112, 70) * 6
                        + noise.field(x, z, 37, 71) * 1.5;
                double weight = smooth(level.getSeaLevel() + 1, level.getSeaLevel() + 13, height) * edge;
                Block limestone = StoneContent.LIMESTONE.base();
                column(level, pos, (int)Math.round(mix(height, hills, weight)), limestone, limestone, 1, depth + 5);
            }
            case PALE_CLAY_SOIL -> {
                Block limestone = StoneContent.LIMESTONE.base();
                double sediment = noise.field(x, z, 64, 72);
                boolean clayPocket = noise.field(x, z, 12, 73) > 0.5 && noise.field(x, z, 55, 77) > 0.1;
                boolean wooded = noise.field(x, z, 55, 74) > 0.14;
                Block cover = wooded ? (noise.field(x, z, 23, 75) > 0.1 ? Blocks.GRASS_BLOCK : Blocks.COARSE_DIRT)
                        : clayPocket ? Blocks.CLAY : sediment < -0.47 ? Blocks.SAND
                        : sediment > 0.4 ? Blocks.LIGHT_GRAY_TERRACOTTA : limestone;
                Block under = wooded ? Blocks.DIRT : cover == Blocks.SAND ? Blocks.SANDSTONE : limestone;
                column(level, pos, height, cover, under, cover == Blocks.SAND ? 2 : 1, depth + 4);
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
                double spacing = 4 + noise.field(x, z, 140, 3) * 1.4;
                double phase = noise.field(x, z, 85, 4) * 3;
                double band = (height + phase) / spacing;
                double terrace = (Math.floor(band) + smooth(0.12, 0.90, band - Math.floor(band))) * spacing - phase;
                double weight = smooth(65, 76, height) * (1 - smooth(135, 170, height)) * edge;
                int target = (int)Math.round(mix(height, terrace + noise.field(x, z, 26, 5), weight * 0.75));
                column(level, pos, target, Blocks.COARSE_DIRT, Blocks.TERRACOTTA, depth, 3 + depth);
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
                double weight = smooth(65, 79, height) * (1 - smooth(92, 125, height)) * edge;
                double lowlands = 72 + (height - 72) * 0.65 + noise.field(x, z, 62, 9) * 3.5;
                column(level, pos, (int)Math.round(mix(height, lowlands, weight)), Blocks.DIRT, Blocks.DIRT, 1, depth + 3);
            }
            case WETLAND_CHANNELS -> {
                int sea = level.getSeaLevel();
                double plain = sea + 1.2 + noise.field(x, z, 128, 40) * 1.2 + noise.field(x, z, 35, 41) * 0.3;
                double channels = smooth(-0.25, 0.22, 0.12 - noise.field(x, z, 72, 42));
                double floor = plain - channels * config.depth();
                double weight = smooth(sea - 12, sea - 5, height) * (1 - smooth(sea + 48, sea + 104, height)) * edge;
                int target = (int)Math.round(mix(height, floor, weight));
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
                double lift = Math.max(0, 83 + noise.field(x, z, 74, 12) * 10 - height);
                int top = (int)Math.round(height + (Math.min(3, lift) * smooth(0, 0.25, edge)
                        + Math.max(0, lift - 3) * smooth(0.25, 1, edge)) * (1 - smooth(88, 112, height)));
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
                double weight = smooth(63, 75, height) * (1 - smooth(88, 130, height)) * edge;
                double valley = height - (height - 64) * 0.35 + noise.field(x, z, 67, 18) * 3;
                column(level, pos, (int)Math.round(mix(height, valley, weight)), Blocks.GRASS_BLOCK, Blocks.DIRT, 1, depth + 3);
            }
            case RED_SAND_SOIL -> column(level, pos, height, Blocks.RED_SAND, Blocks.RED_SANDSTONE, depth + 1, 3);
            case BADLANDS_SOIL -> {
                boolean grassy = noise.field(x, z, 18, 49) + noise.field(x, z, 9, 50) * 0.25 > 0.3;
                Block cover = grassy ? Blocks.GRASS_BLOCK : noise.field(x, z, 35, 20) > 0 ? Blocks.SAND : Blocks.SANDSTONE;
                column(level, pos, height, cover, grassy ? Blocks.DIRT : Blocks.CLAY, grassy ? 1 : depth + 1, 3);
            }
            case PODZOL_SOIL -> column(level, pos, height, Blocks.PODZOL, Blocks.DIRT, 1, depth + 2);
            case COARSE_DIRT_SOIL -> column(level, pos, height, Blocks.COARSE_DIRT, Blocks.DIRT, depth, 3);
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
            case LAVENDER -> plant(level, pos, BiomePlants.LAVENDER);
            case TALL_SPRUCE -> { if (!StructureClearance.blocksTreeOrigin(level, pos)) tallSpruce(level, pos, random, generator); }
            case LUMINOUS_MOSS -> {
                if (noise.field(pos.getX(), pos.getZ(), 24, 21) > -0.22) {
                    set(level, pos.below(), ThemedBlocks.LUMINOUS_MOSS);
                    com.haugen.redux.content.biome.NocturnalPlants.startWorldgenTicks(level, pos.below());
                }
            }
            case CHARRED_TRUNKS, PETRIFIED_TRUNKS -> {
                if (component == Component.PETRIFIED_TRUNKS && ground.is(Blocks.GRASS_BLOCK) || StructureClearance.blocksTreeOrigin(level, pos)) return;
                int height = component == Component.CHARRED_TRUNKS ? 6 + random.nextInt(9) : 3 + random.nextInt(4);
                for (int y = 0; y < height; y++) {
                    if (!level.isEmptyBlock(pos.above(y))) break;
                    set(level, pos.above(y), ThemedBlocks.CHARRED_WOOD);
                }
            }
            case ASH_LAYERS -> {
                if (noise.field(pos.getX(), pos.getZ(), 19, 22) > -0.25) level.setBlock(pos, ThemedBlocks.ASH.defaultBlockState()
                        .setValue(BlockStateProperties.LAYERS, 1 + (int)Math.floor(noise.unit(pos.getX(), pos.getZ(), 11, 23) * 6)), 2);
            }
            case ASH_PATCHES -> { if (!ground.is(Blocks.GRASS_BLOCK)) set(level, pos, ThemedBlocks.ASH); }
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
    public static boolean tallSpruce(WorldGenLevel level, BlockPos pos, RandomSource random,
                                     net.minecraft.world.level.chunk.ChunkGenerator generator) {
        return level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getHolderOrThrow(ReduxConfiguredFeatures.key("mountains/emerald/trees/tall/spruce_tall"))
                .value().place(level, generator, random, pos);
    }
    public static void ancientTree(WorldGenLevel level, BlockPos pos, RandomSource random) {
        AncientOakTree.place(level, pos, random);
    }
    private static void spring(WorldGenLevel level, BlockPos pos, boolean geothermal, LandscapeNoise noise, Predicate<BlockPos> allowed) {
        if (pos.getY() < 64 || pos.getY() > 110 || !natural(level.getBlockState(pos.below()))) return;
        pool(level, pos, geothermal ? Blocks.SMOOTH_BASALT : ThemedBlocks.SPRING_LIMESTONE, geothermal, noise, allowed, false);
    }
    private record PoolColumn(BlockPos ground, double radius) {}
    private static void pool(WorldGenLevel level, BlockPos center, Block lining, boolean vent, LandscapeNoise noise,
                             Predicate<BlockPos> allowed, boolean broad) {
        // Broad springs have a larger water-to-bank ratio and fit inside their own
        // chunk, whose terrain pass is complete. A neighbor's later raw terrain
        // pass must never cut through a finished basin or reject its unfinished rim.
        double radiusX = broad ? 6 + noise.unit(center.getX(), center.getZ(), 31, 24) * 0.7
                : 3.5 + noise.unit(center.getX(), center.getZ(), 31, 24) * 2;
        double radiusZ = broad ? 5.5 + noise.unit(center.getX(), center.getZ(), 29, 25) * 1.2
                : 3 + noise.unit(center.getX(), center.getZ(), 29, 25) * 2;
        double waterEdge = broad ? 0.85 : 0.68;
        var columns = new java.util.ArrayList<PoolColumn>();
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        // Validate the entire basin before writing: skipped columns can leave leaking
        // water shelves, holes in the lining, or pools cut through existing structures.
        int reach = broad ? 8 : 9;
        for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
            int x = center.getX() + dx, z = center.getZ() + dz;
            double radius = Math.sqrt(dx * dx / (radiusX * radiusX) + dz * dz / (radiusZ * radiusZ));
            radius += noise.field(x, z, 8, 26) * (broad ? 0.03 : 0.20);
            if (radius > 1.15) continue;
            BlockPos ground = groundSurface(level, x, z);
            if (!allowed.test(ground) || StructureClearance.blocksOrigin(level, ground) || Math.abs(ground.getY() - center.getY()) > 3 || !level.getFluidState(ground).isEmpty()
                    || !level.getBlockState(ground).canBeReplaced()) return;
            lowest = Math.min(lowest, ground.getY());
            highest = Math.max(highest, ground.getY());
            columns.add(new PoolColumn(ground, radius));
        }
        if (columns.isEmpty() || highest - lowest > 3) return;
        int waterY = lowest - 1;
        for (var column : columns) for (int y = column.ground().getY() - 1; y >= lowest - 5; y--)
            if (!natural(level.getBlockState(column.ground().atY(y)))) return;
        for (var column : columns) {
            BlockPos ground = column.ground();
            int x = ground.getX(), z = ground.getZ();
            double radius = column.radius();
            if (radius < waterEdge) {
                int depth = 1 + (int)Math.round((1 - radius / waterEdge) * 2);
                int floorY = waterY - depth;
                for (int y = floorY - 1; y <= ground.getY(); y++) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (y <= floorY) set(level, at, lining);
                    else if (y <= waterY) set(level, at, Blocks.WATER);
                    else if (natural(level.getBlockState(at)) || level.getBlockState(at).canBeReplaced()) set(level, at, Blocks.AIR);
                }
                if (vent && x == center.getX() && z == center.getZ()) set(level, new BlockPos(x, floorY, z), ThemedBlocks.STEAM_VENT);
            } else {
                // Low banks gradually rejoin the original slope instead of forming a flat circular rim.
                int top = (int)Math.round(mix(waterY + 1, ground.getY(), smooth(waterEdge, 1.15, radius)));
                Block bank = broad ? StoneContent.LIMESTONE.base() : vent && lining == Blocks.CALCITE
                        ? radius < 0.85 ? Blocks.YELLOW_TERRACOTTA : radius < 1.0 ? Blocks.ORANGE_TERRACOTTA : Blocks.CALCITE : lining;
                column(level, ground, top, bank, broad ? bank : Blocks.DIRT, 1 + noise.depth(x, z, 28) / 2, 2);
            }
        }
    }
    private static void fossil(WorldGenLevel level, BlockPos pos) {
        // Sink the 15-block spine and ribs into the soil, leaving only their crowns exposed.
        pos = pos.below(4);
        for (int z = -7; z <= 7; z++) {
            level.setBlock(pos.offset(0, 1, z), Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z), 2);
            if (z % 3 == 0) for (int side : new int[]{-1, 1}) {
                for (int x = 1; x <= 5; x++) {
                    int y = x < 3 ? 3 : x == 3 ? 4 : 3;
                    set(level, pos.offset(side * x, y, z), Blocks.BONE_BLOCK);
                }
                for (int y = 0; y < 3; y++) set(level, pos.offset(side * 5, y, z), Blocks.BONE_BLOCK);
                set(level, pos.offset(side, 2, z), Blocks.BONE_BLOCK);
            }
        }
    }
}
