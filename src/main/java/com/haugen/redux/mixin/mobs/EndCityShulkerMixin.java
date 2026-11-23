package com.haugen.redux.mixin.mobs;

import com.haugen.redux.entity.ShulkerShells;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EndCityPieces.EndCityPiece.class)
abstract class EndCityShulkerMixin {
    @WrapOperation(method = "handleDataMarker", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/ServerLevelAccessor;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean redux$chooseSentryShell(ServerLevelAccessor level, Entity entity, Operation<Boolean> original,
                                           @Local(argsOnly = true) RandomSource random) {
        if (entity instanceof Shulker shulker) ShulkerShells.choose(shulker, random);
        return original.call(level, entity);
    }
}
