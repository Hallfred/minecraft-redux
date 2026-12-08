package com.haugen.redux.mixin;

import com.haugen.redux.content.enchantment.Leeching;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BaseSpawner.class)
abstract class LeechingSpawnerMixin {
    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean redux$markSpawnerSpawn(ServerLevel level, Entity entity, Operation<Boolean> original) {
        Leeching.markSpawnerSpawn(entity);
        return original.call(level, entity);
    }
}
