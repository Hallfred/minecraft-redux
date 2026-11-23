package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.FarmAnimalVariant;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ThrownEgg.class)
abstract class ThrownEggMixin {
    @WrapOperation(method = "onHit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean redux$chooseHatchlingVariant(Level level, Entity entity, Operation<Boolean> original) {
        if (level instanceof ServerLevel server && entity instanceof Chicken chicken) {
            FarmAnimalVariant.set(chicken, FarmAnimalVariant.forSpawn(chicken, server));
        }
        return original.call(level, entity);
    }
}
