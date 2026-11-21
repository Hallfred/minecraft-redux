package com.haugen.redux.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(targets = "net.minecraft.server.dedicated.DedicatedServerProperties$WorldDimensionData")
abstract class DisabledWorldPresetsMixin {
    @ModifyExpressionValue(method = "create", at = @At(value = "INVOKE",
            target = "Ljava/util/Optional;or(Ljava/util/function/Supplier;)Ljava/util/Optional;", ordinal = 1))
    private Optional<ResourceKey<WorldPreset>> redux$selectSupportedPreset(Optional<ResourceKey<WorldPreset>> preset) {
        return preset.map(key -> key.equals(WorldPresets.LARGE_BIOMES) || key.equals(WorldPresets.AMPLIFIED)
                ? WorldPresets.NORMAL : key);
    }
}
