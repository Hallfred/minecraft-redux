package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(AxeItem.class)
public abstract class RemovedLogStrippingMixin {
    @Inject(method = "getStripped", at = @At("RETURN"), cancellable = true)
    private void redux$preventRemovedStrippedBlocks(BlockState state,
                                                    CallbackInfoReturnable<Optional<BlockState>> callback) {
        callback.setReturnValue(callback.getReturnValue()
                .filter(result -> !ReduxContentRemovalPolicy.INSTANCE.removesBlock(result.getBlock())));
    }
}
