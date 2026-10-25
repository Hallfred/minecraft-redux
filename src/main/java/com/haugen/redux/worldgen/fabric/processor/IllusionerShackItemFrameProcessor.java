package com.haugen.redux.worldgen.fabric.processor;

import com.haugen.redux.compat.platform.fabric.ProcessorTypes;
import com.haugen.redux.util.world.processor.IllusionerShackItemFrameProcessorHelper;
import com.haugen.redux.worldgen.processor.StructureEntityProcessor;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureEntityInfo;
import org.jetbrains.annotations.Nullable;

public final class IllusionerShackItemFrameProcessor extends StructureEntityProcessor {
    public static final MapCodec<IllusionerShackItemFrameProcessor> CODEC = MapCodec.unit(IllusionerShackItemFrameProcessor::new);

    private IllusionerShackItemFrameProcessor() {
    }

    @Override
    public StructureEntityInfo processEntity(
            ServerLevelAccessor serverWorldAccess,
            BlockPos structurePiecePos,
            BlockPos structurePieceBottomCenterPos,
            StructureEntityInfo localEntityInfo,
            StructureEntityInfo globalEntityInfo,
            StructurePlaceSettings structurePlacementData
    ) {
        return IllusionerShackItemFrameProcessorHelper.processEntity(
                globalEntityInfo,
                structurePlacementData
        );
    }

    @Nullable
    @Override

    public StructureTemplate.StructureBlockInfo processBlock(
            LevelReader world,
            BlockPos pos,
            BlockPos pivot,
            StructureTemplate.StructureBlockInfo localEntityInfo,
            StructureTemplate.StructureBlockInfo globalEntityInfo,
            StructurePlaceSettings data
    ) {
        return globalEntityInfo;
    }

    @Override

    protected StructureProcessorType<?> getType() {
        return ProcessorTypes.ILLUSIONER_SHACK_ITEM_FRAME_PROCESSOR.get();
    }

}