package com.haugen.redux.worldgen.feature;

import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.worldgen.StructureClearance;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class ReefFormationFeature extends Feature<NoneFeatureConfiguration> {
    private static final List<Block> DEAD_CORALS = List.of(Blocks.DEAD_BRAIN_CORAL_BLOCK, Blocks.DEAD_BUBBLE_CORAL_BLOCK,
            Blocks.DEAD_FIRE_CORAL_BLOCK, Blocks.DEAD_HORN_CORAL_BLOCK, Blocks.DEAD_TUBE_CORAL_BLOCK);
    private final boolean arch;

    public ReefFormationFeature(boolean arch) {
        super(NoneFeatureConfiguration.CODEC);
        this.arch = arch;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var center = context.origin();
        var blocks = new LinkedHashSet<BlockPos>();
        if (!(arch ? planArch(level, center, random, blocks) : planSpire(level, center, random, blocks))) return false;
        // Validate both feet and the entire span before writing a formation, including across chunk edges.
        for (var pos : blocks) if (!canPlace(level, pos)) return false;

        Block limestone = StoneContent.LIMESTONE.base();
        Block deadCoral = DEAD_CORALS.get(random.nextInt(DEAD_CORALS.size()));
        int lowest = blocks.stream().mapToInt(BlockPos::getY).min().orElseThrow();
        int coralBand = lowest + 2 + random.nextInt(4);
        var ledges = new ArrayList<BlockPos>();
        for (var pos : blocks) {
            boolean ledge = !blocks.contains(pos.above());
            boolean exposed = ledge;
            for (Direction side : Direction.Plane.HORIZONTAL) exposed |= !blocks.contains(pos.relative(side));
            float coralChance = Math.abs(pos.getY() - coralBand) <= 1 ? 0.50F : 0.14F;
            Block block = exposed && random.nextFloat() < coralChance ? deadCoral
                    : random.nextFloat() < 0.24F ? Blocks.STONE : limestone;
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (ledge && canPlace(level, pos.above())) ledges.add(pos.above());
        }
        // Pick distinct ledges so both submerged and exposed formations can carry Scarlet Coral.
        int fans = Math.min(1 + random.nextInt(arch ? 5 : 3), ledges.size());
        for (int i = 0; i < fans; i++) {
            var pos = ledges.remove(random.nextInt(ledges.size()));
            var coral = ThemedBlocks.SCARLET_CORAL.defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, level.getBlockState(pos).is(Blocks.WATER));
            if (coral.canSurvive(level, pos)) level.setBlock(pos, coral, Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static boolean planSpire(WorldGenLevel level, BlockPos center, RandomSource random, Set<BlockPos> blocks) {
        int radius = 2 + random.nextInt(2);
        int height = 7 + random.nextInt(10);
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz > radius * radius) continue;
            var floor = floor(level, center.offset(dx, 0, dz));
            if (!supports(level, floor) || Math.abs(floor.getY() - center.getY()) > 3) return false;
            for (int y = floor.getY(); y <= center.getY() + 3; y++) blocks.add(floor.atY(y));
        }
        for (int y = 4; y < height; y++) {
            double progress = (y - 3.0) / (height - 4);
            double width = radius * (1 - 0.83 * progress);
            var axis = center.above(y).relative(lean, (int) Math.round(Math.min(0.5, progress) * 4));
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= width * width) blocks.add(axis.offset(dx, 0, dz));
            }
        }
        return true;
    }

    private static boolean planArch(WorldGenLevel level, BlockPos center, RandomSource random, Set<BlockPos> blocks) {
        Direction across = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = across.getClockWise();
        int span = 5 + random.nextInt(3);
        var left = floor(level, center.relative(across, -span));
        var right = floor(level, center.relative(across, span));
        if (Math.abs(left.getY() - right.getY()) > 5) return false;
        int shoulder = Math.max(left.getY(), right.getY()) + 2;
        int rise = 4 + random.nextInt(4);
        for (int i = -span; i <= span; i++) {
            var column = center.relative(across, i);
            int top = archHeight(i, span, shoulder, rise);
            if (Math.abs(i) >= span - 1) {
                for (int dz = -1; dz <= 1; dz++) {
                    var foot = floor(level, column.relative(side, dz));
                    if (!supports(level, foot) || foot.getY() > top || foot.getY() < shoulder - 8) return false;
                    for (int y = foot.getY(); y <= top; y++) blocks.add(foot.atY(y));
                }
            } else {
                int previous = archHeight(i - 1, span, shoulder, rise);
                int next = archHeight(i + 1, span, shoulder, rise);
                int bottom = Math.min(top, Math.min(previous, next)) - 1;
                for (int y = bottom; y <= top; y++) {
                    blocks.add(column.atY(y));
                    blocks.add(column.relative(side).atY(y));
                }
            }
        }
        return true;
    }

    private static int archHeight(int i, int span, int shoulder, int rise) {
        double across = (double) i / span;
        return shoulder + (int) Math.round(rise * Math.sqrt(1 - across * across));
    }

    private static BlockPos floor(WorldGenLevel level, BlockPos pos) {
        return level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, pos);
    }

    private static boolean supports(WorldGenLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState state = level.getBlockState(below);
        return (state.is(Blocks.SAND) || state.is(StoneContent.LIMESTONE.base()) || state.is(Blocks.STONE)
                || DEAD_CORALS.contains(state.getBlock())) && state.isFaceSturdy(level, below, Direction.UP);
    }

    private static boolean canPlace(WorldGenLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos) || StructureClearance.protects(level, pos)) return false;
        var state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.WATER) && state.getFluidState().isSource();
    }
}
