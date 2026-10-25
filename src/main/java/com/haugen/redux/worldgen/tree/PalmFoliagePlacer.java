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
    public static final MapCodec<PalmFoliagePlacer> CODEC = PalmTrunkPlacer.VARIANT_CODEC
            .optionalFieldOf("variant", "original")
            .xmap(PalmFoliagePlacer::new, placer -> placer.variant);
    private final String variant;
    private final PalmShape.Layout layout;

    public PalmFoliagePlacer() {
        this("original");
    }

    public PalmFoliagePlacer(String variant) {
        super(ConstantInt.of(4), ConstantInt.of(0));
        this.variant = variant;
        this.layout = PalmShape.layout(variant);
    }

    @Override
    protected FoliagePlacerType<?> type() {
        return ReduxTreePlacers.PALM_FOLIAGE;
    }

    @Override
    protected void createFoliage(LevelSimulatedReader level, FoliageSetter setter,
                                 RandomSource random, TreeConfiguration config, int treeHeight,
                                 FoliageAttachment attachment, int foliageHeight, int foliageRadius, int offset) {
        for (BlockPos leaf : layout.leaves()) {
            tryPlaceLeaf(level, setter, random, config,
                    PalmShape.transform(attachment.pos(), leaf, attachment.radiusOffset()));
        }
        // Small clusters of mature coconuts below the crown. The facing points
        // toward the supporting palm log, matching player-placed fruit.
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() > 0.45F) continue;
            BlockPos log = attachment.pos().below(1 + random.nextInt(2));
            BlockPos fruit = log.relative(direction);
            if (level.isStateAtPosition(log, state -> state.is(com.haugen.redux.registry.ReduxBlocks.PALM_LOG))
                    && level.isStateAtPosition(fruit, net.minecraft.world.level.block.state.BlockState::isAir)) {
                setter.set(fruit, com.haugen.redux.registry.ReduxBlocks.COCONUT_CROP.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.CocoaBlock.FACING, direction.getOpposite())
                        .setValue(net.minecraft.world.level.block.CocoaBlock.AGE, 2));
            }
        }
    }

    @Override
    public int foliageHeight(RandomSource random, int height, TreeConfiguration config) {
        return 3;
    }

    @Override
    protected boolean shouldSkipLocation(RandomSource random, int x, int y, int z, int range, boolean large) {
        return false;
    }
}
