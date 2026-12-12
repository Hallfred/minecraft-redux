package com.haugen.redux.worldgen.placement;

import com.haugen.redux.worldgen.LandscapeFeature;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Expose each candidate to the vanilla biome filter before running the decoration. */
public final class LandscapeSurfacePlacement extends PlacementModifier {
    public static final MapCodec<LandscapeSurfacePlacement> CODEC = Codec.BOOL.optionalFieldOf("center", false)
            .xmap(LandscapeSurfacePlacement::new, placement -> placement.center);
    private final boolean center;

    private LandscapeSurfacePlacement(boolean center) {
        this.center = center;
    }

    public boolean center() { return center; }

    @Override public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
        int x = origin.getX() & ~15, z = origin.getZ() & ~15;
        if (center) {
            return Stream.of(LandscapeFeature.groundSurface(context.getLevel(), x + 4 + random.nextInt(8), z + 4 + random.nextInt(8)));
        }
        // Evaluate lazily in the original X-major order so earlier plants can affect later columns.
        return IntStream.range(0, 256).mapToObj(i ->
                LandscapeFeature.groundSurface(context.getLevel(), x + (i >> 4), z + (i & 15)));
    }

    @Override public PlacementModifierType<?> type() { return ReduxPlacementModifiers.LANDSCAPE_SURFACE; }
}
