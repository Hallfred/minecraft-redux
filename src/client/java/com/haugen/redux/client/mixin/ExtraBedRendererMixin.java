package com.haugen.redux.client.mixin;

import com.haugen.redux.client.content.DyeRendering;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.blockentity.BedRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BedRenderer.class)
abstract class ExtraBedRendererMixin {
    @ModifyVariable(method = "render", at = @At("STORE"), ordinal = 0)
    private Material redux$extraBedMaterial(Material original, @Local(argsOnly = true) BedBlockEntity bed) {
        return DyeRendering.material(bed, original);
    }
}
