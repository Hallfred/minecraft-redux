package com.haugen.redux.worldgen.fabric.processor;

import com.haugen.redux.compat.platform.fabric.ProcessorTypes;
import com.haugen.redux.compat.version.VersionedNbt;
import com.haugen.redux.worldgen.processor.StructureEntityProcessor;
import com.mojang.serialization.MapCodec;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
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

    /**
     * Inspired by use in Better Strongholds mod.
     *
     * @author YUNGNICKYOUNG
     * <a href="https://github.com/YUNG-GANG/YUNGs-Better-Strongholds">https://github.com/YUNG-GANG/YUNGs-Better-Strongholds</a>
     */
    @Override
    public StructureEntityInfo processEntity(
            ServerLevelAccessor serverWorldAccess,
            BlockPos structurePiecePos,
            BlockPos structurePieceBottomCenterPos,
            StructureEntityInfo localEntityInfo,
            StructureEntityInfo globalEntityInfo,
            StructurePlaceSettings structurePlacementData
    ) {
        if (!globalEntityInfo.nbt.getString("id").equals("minecraft:item_frame")) {
            return globalEntityInfo;
        }

        RandomSource random = structurePlacementData.getRandom(globalEntityInfo.blockPos);
        CompoundTag newNbt = globalEntityInfo.nbt.copy();
        var itemNbt = VersionedNbt.getCompound(newNbt, "Item");
        itemNbt.putString("id", "minecraft:potion");
        itemNbt.put("tag", Util.make(new CompoundTag(), potionTag ->
                potionTag.putString("Potion", "minecraft:water")));
        newNbt.putByte("ItemRotation", (byte) random.nextInt(8));

        return new StructureEntityInfo(globalEntityInfo.pos, globalEntityInfo.blockPos, newNbt);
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