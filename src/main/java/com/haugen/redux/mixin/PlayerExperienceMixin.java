package com.haugen.redux.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerExperienceMixin {
    @Shadow public int experienceLevel;
    @Shadow public int totalExperience;
    @Shadow public float experienceProgress;

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void redux$clearLegacyExperience(CompoundTag tag, CallbackInfo ci) {
        this.experienceLevel = 0;
        this.totalExperience = 0;
        this.experienceProgress = 0;
    }

    @Inject(method = {"giveExperiencePoints", "giveExperienceLevels"}, at = @At("HEAD"), cancellable = true)
    private void redux$skipExperience(int amount, CallbackInfo ci) {
        ci.cancel();
    }
}
