package com.haugen.redux.worldgen.feature;

import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.worldgen.StructureClearance;
import java.util.ArrayList;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class SulfurPoolFeature extends Feature<NoneFeatureConfiguration> {
    private static final net.minecraft.resources.ResourceLocation CRAGS = com.haugen.redux.MinecraftRedux.id("sulfur_crags");
    public SulfurPoolFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        if (!level.isEmptyBlock(origin)) return false;
        var biome = level.getBiome(origin);
        if (biome.is(CRAGS)) return false;
        boolean cave = biome.is(ReduxBiomes.SULFUR_CAVES);
        if (!cave && !aboveSulfurCaves(level, origin)) return false;
        var center = origin.below();
        double radius = 1.4 + context.random().nextDouble() * 1.3;
        double angle = context.random().nextDouble() * Math.PI;
        double sin = Math.sin(angle), cos = Math.cos(angle);
        var basin = new ArrayList<BlockPos>();
        var banks = new HashSet<BlockPos>();
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            double u = x * cos + z * sin;
            double v = z * cos - x * sin;
            if (Math.hypot(u - 0.25, v * 1.45) >= radius) continue;
            BlockPos pos = center.offset(x, 0, z);
            basin.add(pos);
            for (Direction side : Direction.Plane.HORIZONTAL) banks.add(pos.relative(side));
        }
        basin.forEach(banks::remove);
        // Validate the basin and its rim before carving or adding any water.
        for (BlockPos pos : basin) {
            if (!level.ensureCanWrite(pos) || !level.isEmptyBlock(pos.above())
                    || !level.getBlockState(pos).isSolidRender(level, pos)
                    || !suitableFloor(level.getBlockState(pos.below()), cave)
                    || StructureClearance.protects(level, pos) || StructureClearance.protects(level, pos.below())) return false;
        }
        for (BlockPos pos : banks) {
            if (!level.ensureCanWrite(pos) || !level.getBlockState(pos).isSolidRender(level, pos)
                    || !level.getFluidState(pos).isEmpty() || StructureClearance.protects(level, pos)) return false;
        }
        var sulfur = StoneContent.SULFUR.base().defaultBlockState();
        for (BlockPos pos : banks) level.setBlock(pos, sulfur, Block.UPDATE_CLIENTS);
        for (BlockPos pos : basin) {
            var floor = pos.equals(center) ? DropBlocks.POTENT_SULFUR.defaultBlockState() : sulfur;
            level.setBlock(pos.below(), floor, Block.UPDATE_CLIENTS);
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        if (center.getY() - 2 >= level.getMinBuildHeight() && !StructureClearance.protects(level, center.below(2))
                && suitableFloor(level.getBlockState(center.below(2)), cave)) {
            level.setBlock(center.below(2), Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(center.below(), DropBlocks.POTENT_SULFUR, 20);
        return true;
    }

    private static boolean aboveSulfurCaves(net.minecraft.world.level.WorldGenLevel level, BlockPos surface) {
        for (int depth = 40; depth <= 88 && surface.getY() - depth > level.getMinBuildHeight(); depth += 12) {
            var biome = level.getBiome(surface.below(depth));
            if (biome.is(ReduxBiomes.SULFUR_CAVES)) return true;
        }
        return false;
    }

    private static boolean suitableFloor(net.minecraft.world.level.block.state.BlockState state, boolean cave) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || !cave && (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND))
                || cave && (state.is(StoneContent.SULFUR.base()) || state.is(StoneContent.CINNABAR.base()));
    }
}
