package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.DropBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CactusBlock.class)
abstract class CactusFlowerMixin {
    @Inject(method = "randomTick", at = @At("HEAD"))
    private void redux$growFlower(BlockState state, ServerLevel level, BlockPos pos, RandomSource random,
                                   CallbackInfo ci) {
        if (state.getValue(CactusBlock.AGE) != CactusBlock.MAX_AGE || !level.isEmptyBlock(pos.above())) return;
        if (random.nextInt(10) == 0) level.setBlockAndUpdate(pos.above(), DropBlocks.CACTUS_FLOWER.defaultBlockState());
    }
}
