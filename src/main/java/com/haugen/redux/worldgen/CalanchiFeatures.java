package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

final class CalanchiFeatures {
    static boolean pool(FeaturePlaceContext<LandscapeFeature.Config> context, Predicate<BlockPos> allowed) {
        var random = context.random();
        if (random.nextFloat() >= context.config().chance()) return false;
        var level = context.level();
        int x = (context.origin().getX() & ~15) + 2 + random.nextInt(12);
        int z = (context.origin().getZ() & ~15) + 2 + random.nextInt(12);
        BlockPos floor = floor(level, x, z).below();
        if (floor.getY() < level.getSeaLevel() + 2 || floor.getY() > 72) return false;

        // Validate both blocks of a one-deep pool before carving any of its banks.
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        var cells = java.util.Set.of(floor, floor.relative(direction));
        var banks = new java.util.HashSet<BlockPos>();
        for (var cell : cells) {
            if (!allowed.test(cell) || StructureClearance.blocksOrigin(level, cell) || !level.isEmptyBlock(cell.above())
                    || !sediment(level.getBlockState(cell)) || !solid(level, cell.below(), Direction.UP)) return false;
            for (var side : Direction.Plane.HORIZONTAL) {
                BlockPos bank = cell.relative(side);
                if (cells.contains(bank)) continue;
                if (!allowed.test(bank) || StructureClearance.blocksOrigin(level, bank)
                        || !solid(level, bank, side.getOpposite())) return false;
                if (sediment(level.getBlockState(bank))) banks.add(bank);
            }
        }
        for (var bank : banks) level.setBlock(bank, Blocks.MUD.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (var cell : cells) {
            level.setBlock(cell.below(), Blocks.MUD.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(cell, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    static boolean cypressRows(FeaturePlaceContext<LandscapeFeature.Config> context, Predicate<BlockPos> allowed, LandscapeNoise noise) {
        var level = context.level();
        var tree = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(MinecraftRedux.id("cypress_tree"));
        if (tree == null) return false;
        int startX = context.origin().getX() & ~15, startZ = context.origin().getZ() & ~15;
        boolean placed = false;
        for (int z = startZ; z < startZ + 16; z++) {
            if (Math.floorMod(z, 7) != 0) continue;
            for (int x = startX; x < startX + 16; x++) {
                double bend = noise.field(x, z, 68, 119) * 8;
                if (Math.floorMod(x + (int) Math.round(bend), 26) != 0
                        || noise.field(x, z, 61, 120) < 0.12) continue;
                BlockPos pos = floor(level, x, z);
                if (pos.getY() < 101 || !allowed.test(pos) || StructureClearance.blocksTreeOrigin(level, pos)
                        || !level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) continue;
                boolean flat = true;
                for (var side : Direction.Plane.HORIZONTAL) {
                    var near = pos.relative(side);
                    if (Math.abs(floor(level, near.getX(), near.getZ()).getY() - pos.getY()) > 1) flat = false;
                }
                if (flat) placed |= tree.place(level, context.chunkGenerator(), context.random(), pos);
            }
        }
        return placed;
    }

    private static BlockPos floor(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
    }

    private static boolean solid(WorldGenLevel level, BlockPos pos, Direction face) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, face);
    }

    private static boolean sediment(BlockState state) {
        return state.is(Blocks.PACKED_MUD) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.GRAVEL) || state.is(Blocks.MUD);
    }
}
