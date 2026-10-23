package com.haugen.redux.mixin;

import com.haugen.redux.registry.ReduxBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CocoaBlock.class)
public abstract class CocoaBlockMixin extends HorizontalDirectionalBlock { // <-- Add abstract here
    protected CocoaBlockMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void allowPalmLogs(BlockState state, LevelReader world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockState logState = world.getBlockState(pos.relative(state.getValue(FACING)));

        // If it's a standard jungle log OR one of your custom palm logs, return true
        if (logState.is(ReduxBlocks.PALM_LOG)) {
            cir.setReturnValue(true);
        }
    }
}
