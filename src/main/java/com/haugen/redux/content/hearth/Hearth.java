package com.haugen.redux.content.hearth;

import com.haugen.redux.registry.ReduxTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CampfireBlock;

public final class Hearth {
    private Hearth() {
    }

    public static boolean isValid(LevelReader level, BlockPos campfirePos) {
        var campfire = level.getBlockState(campfirePos);
        if (!campfire.is(BlockTags.CAMPFIRES) || !campfire.getValue(CampfireBlock.LIT)) return false;

        int openings = 0;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                var pos = campfirePos.offset(x, 0, z);
                if (!level.hasChunkAt(pos)) return false;
                var state = level.getBlockState(pos);
                if (state.is(ReduxTags.BlockTags.HEARTH_STONES)) continue;
                if ((x == 0 || z == 0) && state.isAir()) {
                    openings++;
                    continue;
                }
                return false;
            }
        }
        return openings == 1;
    }
}