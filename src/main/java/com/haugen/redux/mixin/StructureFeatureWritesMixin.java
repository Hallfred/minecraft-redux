package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureClearance;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class StructureFeatureWritesMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("RETURN"))
    private void redux$removePlantsAfterSupportChanges(BlockPos pos, BlockState state, int flags, int recursion,
                                                       CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) com.haugen.redux.worldgen.WorldgenPlantSupport.changed((WorldGenRegion) (Object) this, pos);
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void redux$protectBuildingClearance(BlockPos pos, BlockState state, int flags, int recursion,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (StructureClearance.protects((WorldGenRegion) (Object) this, pos, state)) cir.setReturnValue(false);
    }
}
