package com.haugen.redux.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Flag-2 feature writes omit neighbor updates; remove plants whose support a later feature actually replaces. */
public final class WorldgenPlantSupport {
    public static void changed(WorldGenRegion world, BlockPos pos) {
        var above = pos.above();
        if (above.getY() < world.getMaxBuildHeight()) {
            var plant = world.getBlockState(above);
            if ((plant.getBlock() instanceof BushBlock || plant.is(Blocks.BAMBOO)) && !plant.canSurvive(world, above)) {
                // Mushrooms also test light, which is not final during features. Preserve ordinary vanilla light-dependent growth.
                if (!(plant.getBlock() instanceof MushroomBlock && world.getBlockState(pos).isSolidRender(world, pos)))
                    world.setBlock(above, plant.getFluidState().createLegacyBlock(), 2, 0);
            }
        }
        var below = pos.below();
        if (below.getY() >= world.getMinBuildHeight()) {
            var plant = world.getBlockState(below);
            if (plant.getBlock() instanceof DoublePlantBlock && plant.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER) {
                var upper = world.getBlockState(pos);
                if (!upper.is(plant.getBlock()) || upper.getValue(DoublePlantBlock.HALF) != DoubleBlockHalf.UPPER)
                    world.setBlock(below, plant.getFluidState().createLegacyBlock(), 2, 0);
            }
        }
    }
    private WorldgenPlantSupport() {}
}
