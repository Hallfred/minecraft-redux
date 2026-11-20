package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Chicken.class)
abstract class ChickenEggVariantMixin {
    @ModifyArg(method = "aiStep", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/animal/Chicken;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemLike redux$layVariantEgg(ItemLike egg) {
        return FarmAnimalVariant.of((Chicken) (Object) this).egg();
    }
}
