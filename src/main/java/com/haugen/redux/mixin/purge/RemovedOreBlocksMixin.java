package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(OreFeature.class)
public abstract class RemovedOreBlocksMixin {
    // Ore blobs write directly to chunk sections and bypass WorldGenRegion.setBlock.
    @ModifyArg(method = "doPlace", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;"),
            index = 3)
    private BlockState redux$replaceRemovedOreBlocks(BlockState state) {
        return ReduxWorldgenRemovalPolicy.INSTANCE.replaceGeneratedBlock(state);
    }
}
