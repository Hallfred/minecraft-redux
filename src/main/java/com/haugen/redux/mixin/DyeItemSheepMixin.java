package com.haugen.redux.mixin;

import com.haugen.redux.content.dye.SheepWoolDye;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DyeItem.class)
abstract class DyeItemSheepMixin {
    @WrapOperation(method = "interactLivingEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Sheep;getColor()Lnet/minecraft/world/item/DyeColor;"))
    private DyeColor redux$compareVanillaDye(Sheep sheep, Operation<DyeColor> original) {
        return SheepWoolDye.get(sheep) == null ? original.call(sheep) : null;
    }
}
