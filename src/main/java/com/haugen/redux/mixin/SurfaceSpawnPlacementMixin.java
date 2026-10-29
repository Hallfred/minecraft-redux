package com.haugen.redux.mixin;

import com.haugen.redux.content.spawning.SurfaceSpawning;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnPlacements.class)
public abstract class SurfaceSpawnPlacementMixin {
    @Inject(method = "checkSpawnRules(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)Z", at = @At("HEAD"), cancellable = true)
    private static void redux$surfaceSpawns(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason,
                                           BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        if (!SurfaceSpawning.allows(type, level, reason, pos)) cir.setReturnValue(false);
    }
}
