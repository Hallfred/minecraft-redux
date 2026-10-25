// Adapted from VanillaBackport's NetherFossilPieceMixin. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.worldgen;

import com.haugen.redux.registry.ReduxBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class DriedGhastGeneration {
    private DriedGhastGeneration() {
    }

    /**
     * Position-based randomness keeps multi-chunk fossils consistent regardless of generation order.
     */
    public static boolean place(WorldGenLevel level, BoundingBox fossil, BoundingBox generatingChunk) {
        RandomSource random = RandomSource.create(level.getSeed()).forkPositional().at(fossil.getCenter());
        if (random.nextFloat() >= 0.5F) return false;
        BlockPos pos = new BlockPos(fossil.minX() + random.nextInt(fossil.getXSpan()), fossil.minY(),
                fossil.minZ() + random.nextInt(fossil.getZSpan()));
        if (!generatingChunk.isInside(pos) || !level.getBlockState(pos).isAir()) return false;
        return level.setBlock(pos, ReduxBlocks.DRIED_GHAST.defaultBlockState().rotate(Rotation.getRandom(random)), 2);
    }
}
