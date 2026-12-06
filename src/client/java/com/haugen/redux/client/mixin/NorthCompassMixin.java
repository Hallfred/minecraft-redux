package com.haugen.redux.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CompassItemPropertyFunction.class)
abstract class NorthCompassMixin {
    @WrapOperation(method = "getCompassRotation", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/CompassItemPropertyFunction$CompassTarget;getPos(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/core/GlobalPos;"))
    private GlobalPos redux$pointNorth(CompassItemPropertyFunction.CompassTarget target, ClientLevel level,
                                      ItemStack stack, Entity entity, Operation<GlobalPos> original) {
        if (stack.is(Items.COMPASS) && !stack.has(DataComponents.LODESTONE_TRACKER)) {
            // Use a distant point so block-center rounding does not affect the displayed heading.
            return GlobalPos.of(level.dimension(), entity.blockPosition().north(1024));
        }
        return original.call(target, level, stack, entity);
    }
}
