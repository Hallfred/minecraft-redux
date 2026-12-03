package com.haugen.redux.worldgen.feature;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.DeltaFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import java.util.ArrayList;

public class ReduxDeltaFeature extends Feature<DeltaFeatureConfiguration> {

    private static final ImmutableList<Block> CAN_REPLACE;
    private static final int MAX_BANK_DEPTH = 4;

    static {
        CAN_REPLACE = ImmutableList.of(Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.GRASS_BLOCK, Blocks.MUD, Blocks.SAND);
    }

    public ReduxDeltaFeature(Codec<DeltaFeatureConfiguration> codec) {
        super(codec);
    }

    private record Surface(BlockPos ground, boolean blocked) {}

    private static BlockPos findOriginGround(WorldGenLevel level, BlockPos origin) {
        for (int y = origin.getY() + MAX_BANK_DEPTH; y >= origin.getY() - MAX_BANK_DEPTH; y--) {
            BlockPos pos = origin.atY(y);
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) return null;
            if (CAN_REPLACE.contains(state.getBlock())) {
                BlockState above = level.getBlockState(pos.above());
                if (above.isAir() || above.canBeReplaced()) return pos;
            }
        }
        return null;
    }

    private static Surface surface(WorldGenLevel level, int x, int z, int waterY) {
        for (int y = waterY + 1; y >= waterY - MAX_BANK_DEPTH; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) return null;
            if (state.isAir() || state.canBeReplaced()) continue;
            if (y > waterY || !CAN_REPLACE.contains(state.getBlock())) return new Surface(null, true);
            return new Surface(pos, false);
        }
        return null;
    }

    private static boolean canFill(WorldGenLevel level, BlockPos ground, int waterY) {
        BlockState support = level.getBlockState(ground.below());
        if (support.isAir() || !support.getFluidState().isEmpty()) return false;
        for (int y = ground.getY(); y <= waterY; y++) {
            BlockPos pos = ground.atY(y);
            BlockState state = level.getBlockState(pos);
            if (!level.ensureCanWrite(pos) || !state.getFluidState().isEmpty()) return false;
            if (y == ground.getY()) {
                if (!CAN_REPLACE.contains(state.getBlock())) return false;
            } else if (!state.isAir() && !state.canBeReplaced()) {
                return false;
            }
        }
        return level.ensureCanWrite(ground.below());
    }

    private static boolean inside(int x, int z, int radiusX, int radiusZ) {
        return Math.abs(x) <= radiusX && Math.abs(z) <= radiusZ
                && Math.abs(x) + Math.abs(z) <= Math.max(radiusX, radiusZ);
    }

    public boolean place(FeaturePlaceContext<DeltaFeatureConfiguration> context) {
        RandomSource randomSource = context.random();
        WorldGenLevel worldGenLevel = context.level();
        DeltaFeatureConfiguration deltaFeatureConfiguration = context.config();
        BlockPos origin = context.origin();
        BlockPos centerGround = findOriginGround(worldGenLevel, origin);
        if (centerGround == null) return false;

        int radiusX = deltaFeatureConfiguration.size().sample(randomSource);
        int radiusZ = deltaFeatureConfiguration.size().sample(randomSource);
        int rimX = deltaFeatureConfiguration.rimSize().sample(randomSource);
        int rimZ = deltaFeatureConfiguration.rimSize().sample(randomSource);
        int waterY = centerGround.getY();
        var rim = new ArrayList<BlockPos>();
        var water = new ArrayList<BlockPos>();

        for (int dx = -(radiusX + rimX); dx <= radiusX + rimX; dx++) {
            for (int dz = -(radiusZ + rimZ); dz <= radiusZ + rimZ; dz++) {
                if (!inside(dx, dz, radiusX + rimX, radiusZ + rimZ)) continue;
                boolean insideWater = inside(dx, dz, radiusX, radiusZ);
                Surface surface = surface(worldGenLevel, centerGround.getX() + dx, centerGround.getZ() + dz, waterY);
                if (surface == null) return false;
                if (surface.blocked()) continue;
                if (!canFill(worldGenLevel, surface.ground(), waterY)) return false;
                for (int y = surface.ground().getY(); y <= waterY; y++) {
                    BlockPos pos = surface.ground().atY(y);
                    (insideWater ? water : rim).add(pos);
                }
            }
        }

        if (water.isEmpty()) return false;
        for (BlockPos pos : rim) worldGenLevel.setBlock(pos, deltaFeatureConfiguration.rim(), 3);
        for (BlockPos pos : water) {
            worldGenLevel.setBlock(pos, deltaFeatureConfiguration.contents(), 3);
            worldGenLevel.scheduleTick(pos, Fluids.WATER, 1);
        }
        return true;
    }
}
