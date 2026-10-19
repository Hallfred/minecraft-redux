package com.haugen.redux.worldgen.tree;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Fixed prototype: two four-log segments, upper segment offset by one block. */
public final class PalmTrunkPlacer extends TrunkPlacer {
    public static final MapCodec<PalmTrunkPlacer> CODEC = MapCodec.unit(PalmTrunkPlacer::new);

    public PalmTrunkPlacer() { super(8, 0, 0); }

    @Override
    protected TrunkPlacerType<?> type() { return ReduxTreePlacers.PALM_TRUNK; }

    @Override
    public List<FoliagePlacer.FoliageAttachment> placeTrunk(
            LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> setter,
            RandomSource random, int height, BlockPos origin, TreeConfiguration config) {
        // Accept normal sapling soil plus all blocks in the vanilla sand tag.
        if (!level.isStateAtPosition(origin.below(),
                state -> state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND)
                        || state.is(BlockTags.SAND))) {
            return List.of();
        }
        Direction bend = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos upper = origin.relative(bend);
        BlockPos crown = upper.above(8);
        List<BlockPos> logs = new ArrayList<>();
        for (int y = 0; y < 4; y++) logs.add(origin.above(y));
        for (int y = 4; y < 8; y++) logs.add(upper.above(y));

        // Validate the full shape before writing anything, including the offset trunk.
        for (BlockPos pos : logs) {
            if (!TreeFeature.validTreePos(level, pos)) return List.of();
        }
        for (BlockPos pos : PalmShape.leaves(crown)) {
            if (!TreeFeature.validTreePos(level, pos)) return List.of();
        }
        // Preserve sand/red sand rather than replacing it with the dirt provider.
        if (!level.isStateAtPosition(origin.below(), state -> state.is(BlockTags.SAND))) {
            setDirtAt(level, setter, random, origin.below(), config);
        }
        for (BlockPos pos : logs) placeLog(level, setter, random, pos, config);
        return List.of(new FoliagePlacer.FoliageAttachment(crown, 0, false));
    }
}
