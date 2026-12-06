package com.haugen.redux.worldgen.processor;

import com.haugen.redux.registry.ReduxStructureProcessorTypes;
import com.haugen.redux.worldgen.StructureClearance;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/** Restricts gravity-projected paving to exposed natural ground in the placement chunk. */
public final class AncientPathProcessor extends StructureProcessor {
    private static final int MAX_RELIEF = 5;
    public static final MapCodec<AncientPathProcessor> CODEC = MapCodec.unit(new AncientPathProcessor());

    private AncientPathProcessor() {}

    @Override
    public List<StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos origin, BlockPos pivot,
            List<StructureBlockInfo> originals, List<StructureBlockInfo> projected, StructurePlaceSettings settings) {
        var bounds = settings.getBoundingBox();
        var result = new ArrayList<StructureBlockInfo>();
        for (var block : projected) {
            var pos = block.pos();
            if (bounds != null && !bounds.isInside(pos)) continue;
            if (Math.abs(pos.getY() - origin.getY()) > MAX_RELIEF) continue;
            if (level instanceof WorldGenLevel world && StructureClearance.blocksVillageRoad(world, pos)) continue;
            if (canPave(level, pos)) result.add(block);
        }
        return result;
    }

    public static boolean canPave(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.GRAVEL)) && level.isEmptyBlock(pos.above());
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ReduxStructureProcessorTypes.ANCIENT_PATH_PROCESSOR.get();
    }
}
