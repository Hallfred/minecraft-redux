package com.haugen.redux.worldgen.processor;

import com.haugen.redux.registry.ReduxStructureProcessorTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class CitadelBottomProcessor extends StructureProcessor {
    public static final MapCodec<CitadelBottomProcessor> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(
                    BlockState.CODEC.fieldOf("target_block").forGetter(config -> config.targetBlock),
                    BlockState.CODEC.fieldOf("target_block_output").forGetter(config -> config.targetBlockOutput),
                    Direction.CODEC.optionalFieldOf("direction", Direction.DOWN).forGetter(processor -> processor.direction),
                    Codec.intRange(-1, 512).optionalFieldOf("pillar_length", -1).forGetter(config -> config.length))
            .apply(instance, instance.stable(CitadelBottomProcessor::new)));

    public final BlockState targetBlock;
    public final BlockState targetBlockOutput;
    public final Direction direction;
    public final int length;

    private CitadelBottomProcessor(
            BlockState targetBlock,
            BlockState targetBlockOutput,
            Direction direction,
            int length
    ) {
        this.targetBlock = targetBlock;
        this.targetBlockOutput = targetBlockOutput;
        this.direction = direction;
        this.length = length;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(
            LevelReader world,
            BlockPos pos,
            BlockPos pivot,

            StructureTemplate.StructureBlockInfo originalBlockInfo,

            StructureTemplate.StructureBlockInfo currentBlockInfo,
            StructurePlaceSettings structurePlacementData
    ) {
        if (currentBlockInfo.state().is(this.targetBlock.getBlock())) {
            if (
                    world instanceof WorldGenRegion chunkRegion
                            && !chunkRegion.getCenter().equals(new ChunkPos(SectionPos.blockToSectionCoord(currentBlockInfo.pos().getX()), SectionPos.blockToSectionCoord(currentBlockInfo.pos().getZ())))
            ) {
                return currentBlockInfo;
            }

            currentBlockInfo = new StructureTemplate.StructureBlockInfo(
                    currentBlockInfo.pos(),
                    targetBlockOutput,
                    currentBlockInfo.nbt()
            );
            BlockPos.MutableBlockPos mutable = currentBlockInfo.pos().mutable().move(direction);
            // -1 preserves the original vertical fill, while horizontal fills
            // still have a finite budget and never cross the generating chunk.
            int budget = length < 0 ? world.getHeight() : length;
            for (int placed = 0; placed < budget && !world.isOutsideBuildHeight(mutable); placed++) {
                if (world instanceof WorldGenRegion region
                        && (SectionPos.blockToSectionCoord(mutable.getX()) != region.getCenter().x
                        || SectionPos.blockToSectionCoord(mutable.getZ()) != region.getCenter().z)) break;
                if (!world.hasChunk(SectionPos.blockToSectionCoord(mutable.getX()),
                        SectionPos.blockToSectionCoord(mutable.getZ()))) break;
                BlockState currentBlockState = world.getBlockState(mutable);
                if (!currentBlockState.isAir() && world.getFluidState(mutable).isEmpty()) break;
                world.getChunk(mutable).setBlockState(mutable, targetBlockOutput, false);
                mutable.move(direction);
            }
        }

        return currentBlockInfo;
    }

    @Override

    protected StructureProcessorType<?> getType() {
        return ReduxStructureProcessorTypes.CITADEL_BOTTOM_PROCESSOR.get();
    }

}
