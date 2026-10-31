package com.haugen.redux.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorldOpenFlows.class)
public abstract class WorldLoadingWarningMixin {
    @WrapOperation(method = "openWorldCheckWorldStemCompatibility", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"))
    private Lifecycle redux$skipWorldgenWarning(WorldData worldData, Operation<Lifecycle> original) {
        Lifecycle lifecycle = original.call(worldData);
        // Change only this confirmation check; retain the saved world's actual lifecycle.
        return lifecycle == Lifecycle.experimental() && !FeatureFlags.isExperimental(worldData.enabledFeatures())
                ? Lifecycle.stable() : lifecycle;
    }
}
