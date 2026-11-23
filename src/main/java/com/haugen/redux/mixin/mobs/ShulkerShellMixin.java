package com.haugen.redux.mixin.mobs;

import com.haugen.redux.entity.ShulkerShells;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Shulker.class)
abstract class ShulkerShellMixin {
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void redux$chooseShell(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                   SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> cir) {
        ShulkerShells.choose((Shulker) (Object) this, level.getRandom());
    }

    @WrapOperation(method = "hitByShulkerBullet", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/Shulker;setVariant(Ljava/util/Optional;)V"))
    private void redux$inheritShell(Shulker child, Optional<DyeColor> variant, Operation<Void> original) {
        Shulker parent = (Shulker) (Object) this;
        if (ShulkerShells.texture(parent) == null) {
            original.call(child, variant);
        } else {
            ShulkerShells.inherit(parent, child);
        }
    }
}
