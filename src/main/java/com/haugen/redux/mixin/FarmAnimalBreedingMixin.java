package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
abstract class FarmAnimalBreedingMixin {
    @Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
    private void redux$inheritClimateVariant(ServerLevel level, Animal partner, AgeableMob child, CallbackInfo ci) {
        if (child == null || !FarmAnimalVariant.supports(child.getType())) return;
        var parent = level.random.nextBoolean() ? partner : (Animal) (Object) this;
        FarmAnimalVariant.set(child, FarmAnimalVariant.of(parent));
    }
}
