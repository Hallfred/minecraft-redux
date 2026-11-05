package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.CommandContentVisibility;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlagSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CommandBuildContext.class)
public interface RemovedCommandBuildContextMixin {
    @Inject(method = "simple", at = @At("RETURN"), cancellable = true)
    private static void redux$visibleCommandRegistries(HolderLookup.Provider provider, FeatureFlagSet features,
                                                       CallbackInfoReturnable<CommandBuildContext> cir) {
        cir.setReturnValue(CommandContentVisibility.wrap(cir.getReturnValue()));
    }
}
