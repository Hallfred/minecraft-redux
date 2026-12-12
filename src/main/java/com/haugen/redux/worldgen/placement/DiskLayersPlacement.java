package com.haugen.redux.worldgen.placement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Repeated disk centers in ascending order. The biome filter runs at each actual center. */
public final class DiskLayersPlacement extends PlacementModifier {
    public static final MapCodec<DiskLayersPlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(DimensionType.MIN_Y, DimensionType.MAX_Y).fieldOf("min_y").forGetter(p -> p.minY),
            Codec.intRange(DimensionType.MIN_Y, DimensionType.MAX_Y).fieldOf("max_y").forGetter(p -> p.maxY),
            Codec.intRange(1, DimensionType.Y_SIZE).fieldOf("spacing").forGetter(p -> p.spacing)
    ).apply(instance, DiskLayersPlacement::new));

    private final int minY, maxY, spacing;

    private DiskLayersPlacement(int minY, int maxY, int spacing) {
        if (minY > maxY) throw new IllegalArgumentException("Inverted disk layer range");
        this.minY = minY;
        this.maxY = maxY;
        this.spacing = spacing;
    }

    @Override public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
        int upper = Math.min(maxY, context.getLevel().getMaxBuildHeight() - 1);
        var placed = context.topFeature().orElse(null);
        if (context.getLevel() instanceof WorldGenRegion region
                && placed != null && placed.feature().value().config() instanceof DiskConfiguration disk) {
            // A cliff across a chunk edge can rise above the center column. Bound the entire
            // disk using only nonempty sections of the already available dependency chunks.
            int radius = disk.radius().getMaxValue();
            int highest = region.getMinBuildHeight() - 1;
            for (int x = (origin.getX() - radius) >> 4; x <= (origin.getX() + radius) >> 4; x++) {
                for (int z = (origin.getZ() - radius) >> 4; z <= (origin.getZ() + radius) >> 4; z++) {
                    var chunk = region.getChunk(x, z);
                    int index = chunk.getHighestFilledSectionIndex();
                    if (index >= 0) highest = Math.max(highest,
                            SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index) + 1) - 1);
                }
            }
            upper = Math.min(upper, highest + disk.halfHeight());
        }
        if (upper < minY) return Stream.empty();
        return IntStream.rangeClosed(0, (upper - minY) / spacing).map(i -> minY + i * spacing)
                .filter(y -> y >= context.getMinBuildHeight()).mapToObj(origin::atY);
    }

    @Override public PlacementModifierType<?> type() { return ReduxPlacementModifiers.DISK_LAYERS; }
}
