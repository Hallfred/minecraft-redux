package com.haugen.redux.worldgen.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.BiConsumer;

public final class PalmTrunkPlacer extends TrunkPlacer {
    public static final Codec<String> VARIANT_CODEC = Codec.STRING.validate(name ->
            PalmShape.isVariant(name) ? DataResult.success(name)
                    : DataResult.error(() -> "Unknown palm variant: " + name));
    public static final MapCodec<PalmTrunkPlacer> CODEC = VARIANT_CODEC
            .optionalFieldOf("variant", "original")
            .xmap(PalmTrunkPlacer::new, placer -> placer.variant);
    private final String variant;
    private final PalmShape.Layout layout;

    public PalmTrunkPlacer() {
        this("original");
    }

    public PalmTrunkPlacer(String variant) {
        super(PalmShape.layout(variant).height(), 0, 0);
        this.variant = variant;
        this.layout = PalmShape.layout(variant);
    }

    private static boolean soil(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND) || state.is(BlockTags.SAND);
    }

    private static boolean clear(LevelSimulatedReader level, BlockPos pos) {
        if (level instanceof LevelHeightAccessor heights && heights.isOutsideBuildHeight(pos)) return true;
        return !TreeFeature.validTreePos(level, pos);
    }

    @Override
    protected @NotNull TrunkPlacerType<?> type() {
        return ReduxTreePlacers.PALM_TRUNK;
    }

    @Override
    public @NotNull List<FoliagePlacer.FoliageAttachment> placeTrunk(
            LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> setter,
            RandomSource random, int height, BlockPos origin, TreeConfiguration config) {
        int rotation = random.nextInt(4);
        // Check every log, leaf and ground-level support before making any changes.
        for (BlockPos offset : layout.logs()) {
            BlockPos pos = PalmShape.transform(origin, offset, rotation);
            if (clear(level, pos)) return List.of();
            if (offset.getY() == 0 && !level.isStateAtPosition(pos.below(), PalmTrunkPlacer::soil)) {
                return List.of();
            }
        }
        for (BlockPos offset : layout.leaves()) {
            if (clear(level, PalmShape.transform(origin, offset, rotation))) return List.of();
        }
        for (BlockPos offset : layout.logs()) {
            BlockPos pos = PalmShape.transform(origin, offset, rotation);
            if (offset.getY() == 0 && !level.isStateAtPosition(pos.below(), s -> s.is(BlockTags.SAND))) {
                setDirtAt(level, setter, random, pos.below(), config);
            }
            placeLog(level, setter, random, pos, config);
        }
        // Our paired foliage placer interprets pos as the base and radiusOffset as rotation.
        return List.of(new FoliagePlacer.FoliageAttachment(origin, rotation, false));
    }
}
