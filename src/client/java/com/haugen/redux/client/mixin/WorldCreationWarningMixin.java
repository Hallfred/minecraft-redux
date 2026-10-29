package com.haugen.redux.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Lifecycle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.flag.FeatureFlags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CreateWorldScreen.class)
public abstract class WorldCreationWarningMixin {
    @WrapOperation(method = "onCreate()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/WorldOpenFlows;confirmWorldCreation(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/worldselection/CreateWorldScreen;Lcom/mojang/serialization/Lifecycle;Ljava/lang/Runnable;Z)V"))
    private void redux$skipWorldgenWarning(Minecraft minecraft, CreateWorldScreen screen, Lifecycle lifecycle,
                                          Runnable createWorld, boolean skipWarning, Operation<Void> original) {
        boolean worldgenWarning = lifecycle == Lifecycle.experimental()
                && !FeatureFlags.isExperimental(screen.getUiState().getSettings().dataConfiguration().enabledFeatures());
        // Only skip the confirmation. The creation callback retains the actual world lifecycle.
        original.call(minecraft, screen, lifecycle, createWorld, skipWarning || worldgenWarning);
    }
}
