package com.haugen.redux.worldgen.tree;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

public final class PalmFoliagePlacer extends FoliagePlacer {
    public static final MapCodec<PalmFoliagePlacer> CODEC = MapCodec.unit(PalmFoliagePlacer::new);

    public PalmFoliagePlacer() { super(ConstantInt.of(4), ConstantInt.of(0)); }

    @Override
    protected FoliagePlacerType<?> type() { return ReduxTreePlacers.PALM_FOLIAGE; }

    @Override
    protected void createFoliage(LevelSimulatedReader level, FoliageSetter setter,
            RandomSource random, TreeConfiguration config, int treeHeight,
            FoliageAttachment attachment, int foliageHeight, int foliageRadius, int offset) {
        for (BlockPos pos : PalmShape.leaves(attachment.pos())) {
            tryPlaceLeaf(level, setter, random, config, pos);
        }
    }

    @Override
    public int foliageHeight(RandomSource random, int height, TreeConfiguration config) {
        return 3;
    }

    @Override
    protected boolean shouldSkipLocation(RandomSource random, int localX, int localY,
            int localZ, int range, boolean large) {
        return false; // Explicit positions above; vanilla foliage-row helpers are not used.
    }
}
