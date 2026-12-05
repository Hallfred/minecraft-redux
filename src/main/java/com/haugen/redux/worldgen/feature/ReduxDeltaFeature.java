package com.haugen.redux.worldgen.feature;

import com.haugen.redux.worldgen.LandscapeFeature;
import com.haugen.redux.worldgen.StructureClearance;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.DeltaFeatureConfiguration;

public final class ReduxDeltaFeature extends Feature<DeltaFeatureConfiguration> {
    public ReduxDeltaFeature(Codec<DeltaFeatureConfiguration> codec) {
        super(codec);
    }

    private record BasinColumn(BlockPos bed, int surface, boolean sediment) {}
    private record Shore(BlockPos surface, int targetY) {}

    @Override
    public boolean place(FeaturePlaceContext<DeltaFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var config = context.config();
        BlockPos center = findGround(level, context.origin(), context.origin().getY() - 3, context.origin().getY() + 1);
        if (center == null) return false;

        int radiusX = Math.clamp(config.size().sample(random), 1, 16);
        int radiusZ = Math.clamp(config.size().sample(random), 1, 16);
        int rim = Math.clamp(config.rimSize().sample(random), 0, 3);
        int waterY = center.getY() - 1;
        if (waterY - 4 < level.getMinBuildHeight() || waterY + 4 >= level.getMaxBuildHeight()) return false;

        double angle = random.nextDouble() * Math.PI * 2;
        double phase = random.nextDouble() * Math.PI * 2;
        double sin = Math.sin(angle), cos = Math.cos(angle);
        int reach = (int) Math.ceil(Math.max(radiusX, radiusZ) * 1.35) + 2 * rim + 1;
        int width = 2 * reach + 1;
        double[][] outline = new double[width][width];
        for (int x = 0; x < width; x++) for (int z = 0; z < width; z++) {
            double u = ((x - reach) * cos + (z - reach) * sin) / radiusX;
            double v = ((z - reach) * cos - (x - reach) * sin) / radiusZ;
            // Two offset lobes and a few uneven coves, with a common waterline.
            double distance = Math.min(Math.hypot(u + 0.22, v),
                    Math.hypot((u - 0.31) * 1.23, (v + 0.24) * 1.22));
            double bearing = Math.atan2(v, u);
            outline[x][z] = distance + 0.10 * Math.sin(3 * bearing + phase) + 0.06 * Math.cos(5 * bearing - phase);
        }

        var basin = new ArrayList<BasinColumn>();
        var banks = new ArrayList<Shore>();
        for (int x = 1; x < width - 1; x++) for (int z = 1; z < width - 1; z++) {
            double distance = outline[x][z];
            BlockPos at = center.offset(x - reach, -1, z - reach);
            if (distance < 1) {
                int bedY = waterY - depth(distance);
                BlockPos bed = at.atY(bedY);
                BlockPos surface = findGround(level, at, waterY - 1, waterY + 3);
                if (surface == null || !solid(level, bed.below())) return false;
                for (int y = bedY; y <= Math.max(waterY, surface.getY()); y++) {
                    BlockPos pos = at.atY(y);
                    BlockState state = level.getBlockState(pos);
                    if (!canWrite(level, pos) || !state.getFluidState().isEmpty()
                            || (!ground(state) && !state.canBeReplaced())) return false;
                    if (y == bedY && !ground(state)) return false;
                }
                basin.add(new BasinColumn(bed, surface.getY(), distance < 0.55 + 0.12 * Math.sin(x * 1.4 + z * 0.9 + phase)));
            } else {
                int wallDepth = 0;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    double neighbor = outline[x + side.getStepX()][z + side.getStepZ()];
                    if (neighbor < 1) wallDepth = Math.max(wallDepth, depth(neighbor));
                }
                if (wallDepth > 0) {
                    for (int y = waterY - wallDepth + 1; y <= waterY; y++) {
                        if (!solid(level, at.atY(y))) return false;
                    }
                    if (StructureClearance.protects(level, at)) return false;
                }
                // Cut a shallow shelf in the existing ground and taper the cut away from the water.
                double shoreWidth = 2.0 * rim / Math.max(radiusX, radiusZ);
                if (distance < 1 + shoreWidth) {
                    BlockPos surface = findGround(level, at, waterY, waterY + 3);
                    if (surface == null) continue;
                    int targetY = waterY + (int) Math.round((surface.getY() - waterY) * (distance - 1) / shoreWidth);
                    if (targetY >= surface.getY() || !solid(level, surface.atY(targetY))
                            || !canWrite(level, surface.atY(targetY))) continue;
                    boolean clear = true;
                    for (int y = targetY + 1; y <= surface.getY() + 1; y++) {
                        var pos = surface.atY(y);
                        var state = level.getBlockState(pos);
                        if (!canWrite(level, pos) || !state.getFluidState().isEmpty()
                                || !(ground(state) || state.canBeReplaced())) {
                            clear = false;
                            break;
                        }
                    }
                    if (clear) banks.add(new Shore(surface, targetY));
                }
            }
        }

        if (basin.isEmpty()) return false;
        for (Shore bank : banks) {
            BlockPos surface = bank.surface();
            BlockState cover = level.getBlockState(surface);
            for (int y = bank.targetY() + 1; y <= surface.getY() + 1; y++)
                level.setBlock(surface.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (cover.canSurvive(level, surface.atY(bank.targetY())))
                level.setBlock(surface.atY(bank.targetY()), cover, Block.UPDATE_CLIENTS);
        }
        for (var column : basin) {
            BlockPos bed = column.bed();
            if (column.sediment()) level.setBlock(bed, config.rim(), Block.UPDATE_CLIENTS);
            for (int y = bed.getY() + 1; y <= Math.max(waterY, column.surface()); y++) {
                level.setBlock(bed.atY(y), y <= waterY ? config.contents() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            // A plant directly above the cut would otherwise retain its old position.
            BlockPos above = bed.atY(column.surface() + 1);
            if (above.getY() > waterY && !level.isEmptyBlock(above) && level.getBlockState(above).canBeReplaced()
                    && canWrite(level, above)) level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static int depth(double distance) {
        return distance < 0.30 ? 3 : distance < 0.68 ? 2 : 1;
    }

    private static BlockPos findGround(WorldGenLevel level, BlockPos column, int minY, int maxY) {
        for (int y = Math.max(minY, level.getMinBuildHeight()); y <= Math.min(maxY, level.getMaxBuildHeight() - 2); y++) {
            BlockPos pos = column.atY(y);
            BlockState above = level.getBlockState(pos.above());
            if (ground(level.getBlockState(pos)) && above.canBeReplaced() && above.getFluidState().isEmpty()) return pos;
        }
        return null;
    }

    private static boolean ground(BlockState state) {
        return LandscapeFeature.natural(state) || state.is(Blocks.BLACKSTONE) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.SMOOTH_BASALT);
    }

    private static boolean solid(WorldGenLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.isCollisionShapeFullBlock(level, pos);
    }

    private static boolean canWrite(WorldGenLevel level, BlockPos pos) {
        return level.ensureCanWrite(pos) && !StructureClearance.protects(level, pos);
    }
}
