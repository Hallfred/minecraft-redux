package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.projectile.ThrownEgg;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ThrownEgg.class)
abstract class HatchlingVariantMixin {
    @ModifyArg(method = "onHit", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private Entity redux$matchEggVariant(Entity entity) {
        if (entity instanceof Chicken chicken) {
            var stack = ((ThrownEgg) (Object) this).getItem();
            if (stack.is(DropMobs.BLUE_EGG)) FarmAnimalVariant.set(chicken, FarmAnimalVariant.COLD);
            if (stack.is(DropMobs.BROWN_EGG)) FarmAnimalVariant.set(chicken, FarmAnimalVariant.WARM);
        }
        return entity;
    }
}
