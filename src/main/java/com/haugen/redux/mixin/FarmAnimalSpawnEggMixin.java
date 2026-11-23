package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.FarmAnimalVariant;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpawnEggItem.class)
abstract class FarmAnimalSpawnEggMixin {
    @ModifyExpressionValue(method = "spawnOffspringFromSpawnEgg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/AgeableMob;getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/AgeableMob;"))
    private AgeableMob redux$inheritVariant(AgeableMob child, @Local(argsOnly = true) Mob parent) {
        if (child != null && parent instanceof AgeableMob animal && FarmAnimalVariant.supports(child.getType())) {
            FarmAnimalVariant.set(child, FarmAnimalVariant.of(animal));
        }
        return child;
    }
}
