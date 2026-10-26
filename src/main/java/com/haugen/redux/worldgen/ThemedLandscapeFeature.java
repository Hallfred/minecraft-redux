package com.haugen.redux.worldgen;

import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.registry.ReduxBiomes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import static com.haugen.redux.worldgen.LandscapeNoise.*;

/** Chunk-local landforms precede structures; vegetation is placed after ores and springs. */
public final class ThemedLandscapeFeature extends Feature<ThemedLandscapeFeature.Config> {
    public record Config(String theme, boolean terrain, boolean pools) implements FeatureConfiguration {
        public Config(String theme, boolean terrain) { this(theme, terrain, false); }
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.validate(theme -> theme.equals("silver_fir") || ReduxBiomes.contains(theme)
                        ? DataResult.success(theme) : DataResult.error(() -> "Unknown Redux landscape theme: " + theme))
                        .fieldOf("theme").forGetter(Config::theme),
                Codec.BOOL.optionalFieldOf("terrain", false).forGetter(Config::terrain),
                Codec.BOOL.optionalFieldOf("pools", false).forGetter(Config::pools)
        ).apply(instance, Config::new));
    }
    public ThemedLandscapeFeature() { super(Config.CODEC); }

    @Override public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        String theme = context.config().theme();
        RandomSource random = context.random();
        int x0 = context.origin().getX() & ~15, z0 = context.origin().getZ() & ~15;
        if (theme.equals("silver_fir")) return fir(level, context.origin(), random);
        LandscapeNoise noise = new LandscapeNoise(level.getSeed());
        var biomes = biomeQuery(level, context.chunkGenerator());
        if (context.config().pools()) {
            // Lake-stage excavation precedes ores and vegetation, after neighboring terrain passes finish.
            BlockPos center = groundSurface(level, x0 + 4 + random.nextInt(8), z0 + 4 + random.nextInt(8));
            int rarity = theme.equals("blooming_dunes") ? 64 : theme.equals("cypress_fields") ? 14 : 9;
            if (biomes.apply(center).is(ReduxBiomes.byName(theme)) && random.nextInt(rarity) == 0) {
                if (theme.equals("blooming_dunes")) oasis(level, center, context, noise);
                else spring(level, center, theme.equals("tropical_basin"), noise);
            }
            return true;
        }
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            BlockPos pos = context.config().terrain()
                    ? level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR_WG, new BlockPos(x, 0, z))
                    : groundSurface(level, x, z);
            if (!biomes.apply(pos).is(ReduxBiomes.byName(theme))) continue;
            if (context.config().terrain()) terrain(level, pos, theme, noise, biomes);
            else decorate(level, pos, theme, random, noise);
        }
        if (!context.config().terrain()) {
            BlockPos center = groundSurface(level, x0 + 4 + random.nextInt(8), z0 + 4 + random.nextInt(8));
            // Earlier tree features can raise the heightmap into their crowns. Landmarks belong on soil.
            if (biomes.apply(center).is(ReduxBiomes.byName(theme))) {
                if (theme.equals("ancient_forest")) ancientTree(level, center, random);
                if (theme.equals("petrified_badlands") && random.nextInt(7) == 0) fossil(level, center);
            }
        }
        return true;
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(BlockTags.TERRACOTTA)
                || state.is(ThemedBlocks.PEAT_MUD) || state.is(ThemedBlocks.MOSSY_PEAT) || state.is(ThemedBlocks.SCREE)
                || state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)
                || state.is(Blocks.RAW_IRON_BLOCK) || state.is(Blocks.RAW_COPPER_BLOCK)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.CALCITE)
                || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
                || state.is(ThemedBlocks.MARBLE) || state.is(Blocks.SMOOTH_QUARTZ);
    }
    private static void set(WorldGenLevel level, BlockPos pos, Block block) { level.setBlock(pos, block.defaultBlockState(), 2); }

    private static java.util.function.Function<BlockPos, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> biomeQuery(
            WorldGenLevel level, net.minecraft.world.level.chunk.ChunkGenerator generator) {
        var manager = level.getBiomeManager();
        if (manager == null) return level::getBiome; // Bounded test terrain has its own explicit biome map.
        var sampler = level.getLevel().getChunkSource().randomState().sampler();
        var source = generator.getBiomeSource();
        java.util.Map<BlockPos, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> cache = new java.util.HashMap<>();
        // Keep vanilla biome zooming, but sample climate directly: distant chunks may not have BIOMES status yet.
        var safe = manager.withDifferentSource((x, y, z) -> cache.computeIfAbsent(new BlockPos(x, y, z),
                pos -> source.getNoiseBiome(pos.getX(), pos.getY(), pos.getZ(), sampler)));
        return safe::getBiome;
    }

    private static void terrain(WorldGenLevel level, BlockPos pos, String theme, LandscapeNoise noise,
                                java.util.function.Function<BlockPos, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> biomes) {
        if (!natural(level.getBlockState(pos.below()))) return;
        int x = pos.getX(), z = pos.getZ(), height = pos.getY();
        int depth = noise.depth(x, z, 2);
        // Fade elevation changes toward neighboring biomes instead of making a raised biome-sized platform.
        double edge = switch (theme) {
            case "grapevine_fields", "cypress_fields", "marsh", "bamboo_wetlands", "marble_cliffs", "tropical_basin" -> biomeEdge(pos, theme, biomes);
            default -> 1;
        };
        switch (theme) {
            case "grapevine_fields" -> {
                double spacing = 4 + noise.field(x, z, 140, 3) * 1.4;
                double phase = noise.field(x, z, 85, 4) * 3;
                double band = (height + phase) / spacing;
                double terrace = (Math.floor(band) + smooth(0.12, 0.90, band - Math.floor(band))) * spacing - phase;
                double weight = smooth(65, 76, height) * (1 - smooth(135, 170, height)) * edge;
                int target = (int)Math.round(mix(height, terrace + noise.field(x, z, 26, 5), weight * 0.75));
                column(level, pos, target, Blocks.COARSE_DIRT, Blocks.TERRACOTTA, depth, 3 + depth);
                // World-coordinate noise forms irregular patches across terrace and chunk edges.
                if (noise.field(x, z, 28, 45) + noise.field(x, z, 9, 46) * 0.25 > 0.08
                        && level.getBlockState(pos.atY(target - 1)).is(Blocks.COARSE_DIRT))
                    set(level, pos.atY(target - 1), Blocks.GRASS_BLOCK);
            }
            case "alpine_massif" -> {
                Block cover = noise.field(x, z, 30, 6) > 0.1 ? Blocks.PACKED_ICE : ThemedBlocks.SCREE;
                column(level, pos, height, cover, ThemedBlocks.SCREE, depth + 1, 2);
                if (noise.field(x, z, 17, 7) > -0.12 && level.isEmptyBlock(pos)) {
                    int drift = 1 + (int)(noise.unit(x, z, 12, 8) * 3);
                    for (int dy = 0; dy < drift; dy++) set(level, pos.below(dy), Blocks.POWDER_SNOW);
                }
            }
            case "cypress_fields" -> {
                double weight = smooth(65, 79, height) * (1 - smooth(92, 125, height)) * edge;
                double lowlands = 72 + (height - 72) * 0.65 + noise.field(x, z, 62, 9) * 3.5;
                Block cover = noise.field(x, z, 31, 47) > 0.32 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK;
                column(level, pos, (int)Math.round(mix(height, lowlands, weight)), cover, Blocks.DIRT, 1, depth + 3);
            }
            case "marsh", "bamboo_wetlands" -> wetland(level, pos, theme.equals("bamboo_wetlands"), noise, edge, depth);
            case "marble_cliffs" -> {
                double lift = Math.max(0, 83 + noise.field(x, z, 74, 12) * 10 - height);
                int top = (int)Math.round(height + lift * (1 - smooth(88, 112, height)) * edge);
                if (height >= 60 && height < 112) {
                    double warp = noise.field(x, z, 55, 13) * 5;
                    for (int y = Math.max(level.getMinBuildHeight(), height - 8 - depth); y < top; y++) {
                        BlockPos at = new BlockPos(pos.getX(), y, pos.getZ());
                        int band = Math.floorMod((int)Math.floor((y + warp) / 3.5), 5);
                        if (y >= height || natural(level.getBlockState(at)))
                            set(level, at, band == 0 ? Blocks.SMOOTH_QUARTZ : band == 2 ? Blocks.CALCITE : ThemedBlocks.MARBLE);
                    }
                    if (noise.field(x, z, 37, 34) > 0.16 && level.isEmptyBlock(pos.atY(top))) set(level, pos.atY(top - 1), ThemedBlocks.MARBLE_GRASS);
                    // Warped cave paths and uneven ceilings replace identical sea-level slots.
                    if (Math.abs(noise.field(x, z, 48, 14)) < 0.18 && top >= 72) {
                        int floor = 59 + (int)Math.floor(noise.unit(x, z, 19, 15) * 3);
                        int roof = 65 + (int)Math.floor(noise.unit(x, z, 25, 16) * 4);
                        for (int y = floor + 1; y <= roof; y++) set(level, pos.atY(y), y < 63 ? Blocks.WATER : Blocks.AIR);
                        set(level, pos.atY(floor), ThemedBlocks.MARBLE);
                        if (noise.chance(x, z, 17) < 0.10) {
                            set(level, new BlockPos(pos.getX(), 62, pos.getZ()), ThemedBlocks.MARBLE);
                            Block flora = noise.chance(x, z, 32) < 0.65 ? com.haugen.redux.content.plant.BiomePlants.FOAMY_SUCCULENT : ThemedBlocks.BLUE_GROTTO_FLOWER;
                            set(level, new BlockPos(pos.getX(), 63, pos.getZ()), flora);
                        }
                    }
                }
            }
            case "tropical_basin" -> {
                double weight = smooth(63, 75, height) * (1 - smooth(88, 130, height)) * edge;
                double valley = height - (height - 64) * 0.35 + noise.field(x, z, 67, 18) * 3;
                column(level, pos, (int)Math.round(mix(height, valley, weight)), Blocks.GRASS_BLOCK, Blocks.DIRT, 1, depth + 3);
            }
            case "blooming_dunes" -> column(level, pos, height, noise.field(x, z, 32, 19) > 0.2 ? Blocks.COARSE_DIRT : Blocks.SAND, Blocks.SANDSTONE, depth + 1, 3);
            case "scorched_dunes" -> column(level, pos, height, Blocks.RED_SAND, Blocks.RED_SANDSTONE, depth + 1, 3);
            case "petrified_badlands" -> column(level, pos, height, noise.field(x, z, 35, 20) > 0 ? Blocks.GRAVEL : Blocks.WHITE_TERRACOTTA, Blocks.CLAY, depth + 1, 3);
            case "ancient_forest" -> column(level, pos, height, Blocks.PODZOL, Blocks.DIRT, 1, depth + 2);
            case "charred_forest" -> column(level, pos, height, Blocks.COARSE_DIRT, Blocks.DIRT, depth, 3);
            case "alpine_meadows", "golden_wilds" -> {
                Block cover = noise.field(x, z, 30, 48) > 0.38 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK;
                column(level, pos, height, cover, Blocks.DIRT, 1, depth + 2);
            }
            default -> { }
        }
    }

    private static void wetland(WorldGenLevel level, BlockPos pos, boolean bamboo, LandscapeNoise noise, double edge, int depth) {
        int sea = level.getSeaLevel();
        int height = pos.getY(), x = pos.getX(), z = pos.getZ();
        // Compress the original hills into a nearly level floodplain, with broad hummocks and channels.
        double plain = sea + 1.2 + noise.field(x, z, 128, 40) * 1.2 + noise.field(x, z, 35, 41) * 0.3;
        double channels = smooth(-0.25, 0.22, 0.12 - noise.field(x, z, 72, 42));
        double floor = plain - channels * (bamboo ? 4.8 : 2.8);
        double weight = smooth(sea - 12, sea - 5, height) * (1 - smooth(sea + 48, sea + 104, height)) * edge;
        int target = (int)Math.round(mix(height, floor, weight));
        if (bamboo) column(level, pos, target, ThemedBlocks.MOSSY_PEAT, ThemedBlocks.PEAT_MUD, 1, depth + 3);
        else if (target > sea && noise.field(x, z, 28, 49) > 0.20)
            column(level, pos, target, Blocks.GRASS_BLOCK, Blocks.DIRT, 1, depth + 2);
        else column(level, pos, target, Blocks.MUD, Blocks.DIRT, depth + 1, 2);
        // All connected pools share sea level, including areas that started below the waterline.
        for (int y = target; y < sea; y++) {
            BlockPos water = pos.atY(y);
            if (level.getBlockState(water).canBeReplaced()) set(level, water, Blocks.WATER);
        }
    }

    private static double biomeEdge(BlockPos pos, String theme,
                                    java.util.function.Function<BlockPos, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> biomes) {
        double weight = 1;
        boolean wetland = theme.equals("marsh") || theme.equals("bamboo_wetlands");
        int radius = wetland ? 48 : 12;
        int step = wetland ? 4 : 2;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int distance = step; distance <= radius; distance += step) {
                var biome = biomes.apply(pos.relative(direction, distance));
                boolean same = wetland ? biome.is(ReduxBiomes.MARSH) || biome.is(ReduxBiomes.BAMBOO_WETLANDS)
                        : biome.is(ReduxBiomes.byName(theme));
                if (!same) {
                    int boundary = distance;
                    if (wetland) for (int fine = distance - step + 1; fine < distance; fine++) {
                        var closer = biomes.apply(pos.relative(direction, fine));
                        if (!closer.is(ReduxBiomes.MARSH) && !closer.is(ReduxBiomes.BAMBOO_WETLANDS)) {
                            boundary = fine;
                            break;
                        }
                    }
                    weight = Math.min(weight, smooth(0, radius, boundary - 1));
                    break;
                }
            }
        }
        return weight;
    }

    /** Variable soil horizons stop at cave air and leave existing structures alone. */
    private static void column(WorldGenLevel level, BlockPos original, int target, Block top, Block under, int coverDepth, int subsoilDepth) {
        target = Math.max(level.getMinBuildHeight() + coverDepth + subsoilDepth, Math.min(level.getMaxBuildHeight() - 2, target));
        for (int y = original.getY() - 1; y >= target; y--) {
            BlockPos cut = original.atY(y);
            BlockState old = level.getBlockState(cut);
            if (natural(old) || old.canBeReplaced() || old.is(Blocks.PUMPKIN) || old.is(Blocks.VINE) || old.is(BlockTags.LEAVES)) set(level, cut, Blocks.AIR);
        }
        for (int y = original.getY(); y < target; y++) {
            BlockPos fill = original.atY(y);
            if (level.getBlockState(fill).canBeReplaced()) set(level, fill, under);
        }
        for (int dy = 1; dy <= coverDepth + subsoilDepth; dy++) {
            BlockPos at = original.atY(target - dy);
            if (!natural(level.getBlockState(at))) break;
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

    private static BlockPos groundSurface(WorldGenLevel level, int x, int z) {
        // Decoration must use the updated terrain, not the pre-feature worldgen heightmap.
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        for (int i = 0; i < 64 && pos.getY() > level.getMinBuildHeight(); i++) {
            BlockState below = level.getBlockState(pos.below());
            if (below.isAir() || below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS)
                    || below.is(BlockTags.REPLACEABLE_BY_TREES) || below.getBlock() instanceof BushBlock
                    || below.getBlock() instanceof BaseCoralPlantTypeBlock || below.is(ThemedBlocks.ANCIENT_LOG)
                    || below.canBeReplaced()) pos = pos.below();
            else break;
        }
        return pos;
    }

    private static void decorate(WorldGenLevel level, BlockPos pos, String theme, RandomSource random, LandscapeNoise noise) {
        BlockState ground = level.getBlockState(pos.below());
        if ((theme.equals("tropical_basin") || theme.equals("ancient_forest")) && random.nextInt(20) == 0)
            canopyVines(level, pos, random);
        if (theme.equals("marsh") && random.nextInt(64) == 0) {
            BlockPos waterTop = pos;
            while (waterTop.getY() < pos.getY() + 5 && level.getBlockState(waterTop).is(Blocks.WATER)) waterTop = waterTop.above();
            if (waterTop.getY() > pos.getY()) plant(level, waterTop, Blocks.LILY_PAD);
        }
        if (theme.equals("bamboo_wetlands") && (ground.is(ThemedBlocks.PEAT_MUD) || ground.is(ThemedBlocks.MOSSY_PEAT))) {
            // Waterlogged stems support living bamboo above the waterline.
            if (random.nextInt(8) == 0) {
                int waterTop = pos.getY();
                while (waterTop < 70 && level.getBlockState(pos.atY(waterTop)).is(Blocks.WATER)) waterTop++;
                for (int y = pos.getY(); y < waterTop; y++) level.setBlock(pos.atY(y), Blocks.BAMBOO.defaultBlockState()
                        .setValue(BlockStateProperties.WATERLOGGED, true).setValue(BambooStalkBlock.AGE, 1), 2);
                for (int y = waterTop; y < waterTop + 10 + random.nextInt(8); y++) {
                    if (!level.isEmptyBlock(pos.atY(y))) break;
                    level.setBlock(pos.atY(y), Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.LEAVES,
                            net.minecraft.world.level.block.state.properties.BambooLeaves.LARGE), 2);
                }
            }
            return;
        }
        if (!natural(ground) && !ground.is(ThemedBlocks.LUMINOUS_MOSS)) return;
        if (!level.isEmptyBlock(pos)) return;
        switch (theme) {
            case "cypress_fields", "grapevine_fields", "tropical_basin" -> {
                if (random.nextInt(120) == 0) plant(level, pos, theme.equals("tropical_basin") ? Blocks.FERN : Blocks.DANDELION);
                if (random.nextFloat() < 0.25 + noise.field(pos.getX(), pos.getZ(), 24, 33) * 0.15) {
                    if (random.nextInt(7) == 0 && level.isEmptyBlock(pos.above()) && Blocks.TALL_GRASS.defaultBlockState().canSurvive(level, pos))
                        DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), pos, 2);
                    else plant(level, pos, Blocks.SHORT_GRASS);
                }
            }
            case "alpine_massif" -> { if (pos.getY() < 205 && random.nextInt(115) == 0) fir(level, pos, random); }
            case "alpine_meadows" -> {
                if (random.nextInt(5) == 0) plant(level, pos, random.nextBoolean() ? Blocks.ALLIUM : Blocks.AZURE_BLUET);
                else if (random.nextInt(130) == 0) fir(level, pos, random);
                else if (random.nextInt(4) == 0) plant(level, pos, Blocks.SHORT_GRASS);
            }
            case "golden_wilds" -> {
                if (random.nextInt(120) == 0) plant(level, pos, random.nextBoolean() ? Blocks.CORNFLOWER : Blocks.DANDELION);
                else if (random.nextInt(9) == 0) plant(level, pos, com.haugen.redux.content.plant.BiomePlants.GOLDEN_GRASS);
                else if (random.nextInt(4) == 0) plant(level, pos, Blocks.SHORT_GRASS);
            }
            case "ancient_forest" -> {
                if (noise.field(pos.getX(), pos.getZ(), 24, 21) > -0.22) {
                    set(level, pos.below(), ThemedBlocks.LUMINOUS_MOSS);
                    com.haugen.redux.content.biome.NocturnalPlants.startWorldgenTicks(level, pos.below());
                }
                if (random.nextInt(6) == 0 && level.isEmptyBlock(pos.above()) && ThemedBlocks.MEGA_FERN.defaultBlockState().canSurvive(level, pos)) {
                    DoublePlantBlock.placeAt(level, ThemedBlocks.MEGA_FERN.defaultBlockState(), pos, 2);
                    com.haugen.redux.content.biome.NocturnalPlants.startWorldgenTicks(level, pos);
                    com.haugen.redux.content.biome.NocturnalPlants.startWorldgenTicks(level, pos.above());
                } else if (random.nextInt(90) == 0) plant(level, pos, Blocks.BROWN_MUSHROOM);
            }
            case "marsh" -> { if (random.nextInt(14) == 0) plant(level, pos, random.nextInt(4) == 0 ? Blocks.FERN : Blocks.SHORT_GRASS); }
            case "marble_cliffs" -> {
                if (ground.is(ThemedBlocks.MARBLE_GRASS) && random.nextInt(10) == 0)
                    plant(level, pos, random.nextInt(18) == 0 ? com.haugen.redux.content.plant.BiomePlants.LAVENDER : Blocks.SHORT_GRASS);
            }
            case "scorched_dunes" -> { if (random.nextInt(180) == 0) plant(level, pos, Blocks.DEAD_BUSH); }
            case "charred_forest" -> {
                if (random.nextInt(75) == 0) {
                    for (int y = 0, height = 6 + random.nextInt(9); y < height; y++) {
                        if (!level.isEmptyBlock(pos.above(y))) break;
                        set(level, pos.above(y), ThemedBlocks.CHARRED_WOOD);
                    }
                } else if (noise.field(pos.getX(), pos.getZ(), 19, 22) > -0.25) {
                    Block ash = random.nextInt(24) == 0 ? ThemedBlocks.HOT_ASH : ThemedBlocks.ASH;
                    int layers = 1 + (int)Math.floor(noise.unit(pos.getX(), pos.getZ(), 11, 23) * 6);
                    level.setBlock(pos, ash.defaultBlockState().setValue(BlockStateProperties.LAYERS, layers), 2);
                }
            }
            case "blooming_dunes" -> {
                if (random.nextInt(7) == 0) {
                    var plants = com.haugen.redux.content.plant.BiomePlants.SUCCULENTS;
                    plant(level, pos, plants.get(random.nextInt(plants.size())));
                } else if (random.nextInt(9) == 0) plant(level, pos, com.haugen.redux.content.plant.BiomePlants.GOLDEN_GRASS);
            }
            case "petrified_badlands" -> {
                if (random.nextInt(180) == 0) for (int y = 0, height = 3 + random.nextInt(4); y < height; y++) set(level, pos.above(y), ThemedBlocks.CHARRED_WOOD);
                else if (random.nextInt(3) == 0) set(level, pos, ThemedBlocks.ASH);
            }
            default -> { }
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
    public static boolean fir(WorldGenLevel level, BlockPos pos, RandomSource random) {
        int height = 11 + random.nextInt(8);
        if (pos.getY() + height + 2 >= level.getMaxBuildHeight() || !natural(level.getBlockState(pos.below()))) return false;
        for (int y = 0; y <= height; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockState state = level.getBlockState(pos.offset(x, y, z));
            if (!state.isAir() && !state.is(BlockTags.REPLACEABLE_BY_TREES) && !state.is(ThemedBlocks.SILVER_FIR_SAPLING)) return false;
        }
        for (int y = 3; y <= height; y++) {
            int radius = y == height ? 0 : Math.min(3, 1 + (height - y) / 5);
            if (y % 3 == 0) radius = Math.max(1, radius - 1);
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (Math.abs(x) + Math.abs(z) > radius + 1) continue;
                BlockPos at = pos.offset(x, y, z);
                if (level.getBlockState(at).canBeReplaced()) level.setBlock(at, ThemedBlocks.SILVER_FIR_LEAVES.defaultBlockState()
                        .setValue(LeavesBlock.DISTANCE, Math.min(6, Math.max(1, Math.abs(x) + Math.abs(z)))), 2);
            }
        }
        for (int y = 0; y < height; y++) set(level, pos.above(y), ThemedBlocks.SILVER_FIR_LOG);
        set(level, pos.below(), Blocks.DIRT);
        return true;
    }
    public static void ancientTree(WorldGenLevel level, BlockPos pos, RandomSource random) {
        int height = 27 + random.nextInt(12);
        if (pos.getY() + height + 5 >= level.getMaxBuildHeight() || !level.getFluidState(pos).isEmpty()) return;
        // Check the whole trunk footprint before writing; short foundations follow uneven soil.
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos ground = groundSurface(level, pos.getX() + x, pos.getZ() + z);
            if (Math.abs(ground.getY() - pos.getY()) > 3 || !natural(level.getBlockState(ground.below()))
                    || !level.getFluidState(ground).isEmpty()) return;
        }
        for (int y = 0; y < height + 5; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockState state = level.getBlockState(pos.offset(x, y, z));
            if (!state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.LEAVES)
                    && !(y < 3 && natural(state))) return;
        }
        for (int y = height - 6; y <= height + 3; y++) {
            int radius = y > height ? 4 : 8;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                BlockPos at = pos.offset(x, y, z);
                if (level.getBlockState(at).canBeReplaced()) level.setBlock(at,
                        ThemedBlocks.ANCIENT_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
            }
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            int bottom = Math.min(pos.getY(), groundSurface(level, pos.getX() + x, pos.getZ() + z).getY());
            for (int y = bottom; y < pos.getY() + height; y++) set(level, new BlockPos(pos.getX() + x, y, pos.getZ() + z), ThemedBlocks.ANCIENT_LOG);
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int previousTop = pos.getY() + 3;
            for (int length = 2; length < 6; length++) {
                BlockPos root = pos.relative(direction, length);
                BlockPos ground = groundSurface(level, root.getX(), root.getZ());
                if (Math.abs(ground.getY() - pos.getY()) > 4 || ground.getY() > previousTop + 1
                        || !natural(level.getBlockState(ground.below())) || !level.getFluidState(ground).isEmpty()) break;
                int top = Math.max(ground.getY(), pos.getY() + Math.max(0, 3 - length / 2));
                // Solid buttresses reach the local ground rather than leaving elevated log strips.
                for (int y = ground.getY(); y <= top; y++) {
                    BlockPos at = new BlockPos(root.getX(), y, root.getZ());
                    if (level.getBlockState(at).canBeReplaced()) set(level, at, ThemedBlocks.ANCIENT_LOG);
                }
                previousTop = top;
            }
        }
    }
    private static void spring(WorldGenLevel level, BlockPos pos, boolean geothermal, LandscapeNoise noise) {
        if (pos.getY() < 64 || pos.getY() > 110 || !natural(level.getBlockState(pos.below()))) return;
        pool(level, pos, geothermal ? Blocks.SMOOTH_BASALT : ThemedBlocks.SPRING_LIMESTONE, false, geothermal, noise);
    }
    private static void oasis(WorldGenLevel level, BlockPos pos, FeaturePlaceContext<Config> context, LandscapeNoise noise) {
        if (pos.getY() < 64 || pos.getY() > 95 || !natural(level.getBlockState(pos.below()))) return;
        if (!pool(level, pos, Blocks.CLAY, true, false, noise)) return;
        var tree = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                .get(com.haugen.redux.MinecraftRedux.id("palm"));
        if (tree != null) tree.place(level, context.chunkGenerator(), context.random(), groundSurface(level, pos.getX() + 6, pos.getZ()));
    }
    private record PoolColumn(BlockPos ground, double radius) {}
    private static boolean pool(WorldGenLevel level, BlockPos center, Block lining, boolean oasis, boolean vent, LandscapeNoise noise) {
        double radiusX = (oasis ? 6 : 3.5) + noise.unit(center.getX(), center.getZ(), 31, 24) * 2;
        double radiusZ = (oasis ? 5 : 3) + noise.unit(center.getX(), center.getZ(), 29, 25) * 2;
        var columns = new java.util.ArrayList<PoolColumn>();
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        // Validate the entire basin before writing: skipped columns can leave leaking
        // water shelves, holes in the lining, or pools cut through existing structures.
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
            int x = center.getX() + dx, z = center.getZ() + dz;
            double radius = Math.sqrt(dx * dx / (radiusX * radiusX) + dz * dz / (radiusZ * radiusZ));
            radius += noise.field(x, z, 8, 26) * 0.20;
            if (radius > 1.15) continue;
            BlockPos ground = groundSurface(level, x, z);
            if (Math.abs(ground.getY() - center.getY()) > 3 || !level.getFluidState(ground).isEmpty()
                    || !level.getBlockState(ground).canBeReplaced()) return false;
            lowest = Math.min(lowest, ground.getY());
            highest = Math.max(highest, ground.getY());
            columns.add(new PoolColumn(ground, radius));
        }
        if (columns.isEmpty() || highest - lowest > 3) return false;
        int waterY = lowest - 1;
        for (var column : columns) for (int y = column.ground().getY() - 1; y >= lowest - 5; y--)
            if (!natural(level.getBlockState(column.ground().atY(y)))) return false;
        for (var column : columns) {
            BlockPos ground = column.ground();
            int x = ground.getX(), z = ground.getZ();
            double radius = column.radius();
            if (radius < 0.68) {
                int depth = 1 + (int)Math.round((1 - radius / 0.68) * 2);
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
                int top = (int)Math.round(mix(waterY + 1, ground.getY(), smooth(0.68, 1.15, radius)));
                if (oasis) column(level, ground, top, Blocks.GRASS_BLOCK, Blocks.DIRT, 1, 2 + noise.depth(x, z, 27));
                else column(level, ground, top, lining, Blocks.DIRT, 1 + noise.depth(x, z, 28) / 2, 2);
            }
        }
        return true;
    }
    private static void fossil(WorldGenLevel level, BlockPos pos) {
        // A local 15-block spine with five pairs of exposed ribs.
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
