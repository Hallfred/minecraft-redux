package com.haugen.redux.worldgen.placement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Accepts dry banks near exposed surface water, not underground pools.
 */
public final class NearSurfaceWaterFilter extends PlacementFilter {
    public static final MapCodec<NearSurfaceWaterFilter> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(1, 12).fieldOf("radius").forGetter(filter -> filter.radius),
                    Codec.intRange(1, 8).fieldOf("max_bank_height").forGetter(filter -> filter.maxBankHeight)
            ).apply(instance, NearSurfaceWaterFilter::new));
    private final int radius;
    private final int maxBankHeight;

    public NearSurfaceWaterFilter(int radius, int maxBankHeight) {
        if (radius < 1 || radius > 12 || maxBankHeight < 1 || maxBankHeight > 8) {
            throw new IllegalArgumentException("Invalid palm water-filter dimensions");
        }
        this.radius = radius;
        this.maxBankHeight = maxBankHeight;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        var level = context.getLevel();
        var water = new BlockPos.MutableBlockPos();
        var aboveWater = new BlockPos.MutableBlockPos();
        int radiusSquared = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radiusSquared) continue;
                int x = pos.getX() + dx;
                int z = pos.getZ() + dz;
                // WORLD_SURFACE includes fluids: the block below this height must
                // actually be water. Buried water is never considered.
                int waterY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                int bankHeight = pos.getY() - waterY;
                if (bankHeight < 1 || bankHeight > maxBankHeight) continue;
                water.set(x, waterY, z);
                var fluid = level.getFluidState(water);
                if (fluid.is(FluidTags.WATER) && fluid.isSource()
                        && level.getBlockState(aboveWater.set(x, waterY + 1, z)).isAir()) return true;
            }
        }
        return false;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ReduxPlacementModifiers.NEAR_SURFACE_WATER;
    }
}
