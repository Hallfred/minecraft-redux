package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(WorldGenRegion.class)
public abstract class RemovedWorldgenBlocksMixin {
    @ModifyVariable(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), argsOnly = true)
    private BlockState redux$replaceRemovedGeneratedBlocks(BlockState state) {
        return ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(state);
    }
}
