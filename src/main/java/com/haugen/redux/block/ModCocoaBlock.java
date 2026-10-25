package com.haugen.redux.block;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ModCocoaBlock extends CocoaBlock {
    private final TagKey<Block> validLogsTag;

    public ModCocoaBlock(TagKey<Block> validLogsTag, Properties properties) {
        super(properties);
        this.validLogsTag = validLogsTag;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        // Overrides vanilla check to read your custom tag instead of vanilla jungle logs
        BlockState logState = world.getBlockState(pos.relative(state.getValue(FACING)));
        return logState.is(this.validLogsTag);
    }
}
