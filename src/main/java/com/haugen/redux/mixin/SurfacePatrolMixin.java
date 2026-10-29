package com.haugen.redux.mixin;

import com.haugen.redux.content.spawning.SurfaceSpawning;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Also covers Redux's illusioner and iceologer patrol spawners. */
@Mixin(PatrollingMonster.class)
public abstract class SurfacePatrolMixin {
    @Inject(method = "checkPatrollingMonsterSpawnRules(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/MobSpawnType;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)Z", at = @At("HEAD"), cancellable = true)
    private static void redux$surfacePatrols(EntityType<?> type, LevelAccessor level, MobSpawnType reason,
                                            BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof ServerLevelAccessor server && !SurfaceSpawning.allows(type, server, reason, pos)) cir.setReturnValue(false);
    }
}
