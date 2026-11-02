package com.haugen.redux.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Repair the feature ID stored in structure starts generated before the chorus placement fix. */
@Mixin(PoolElementStructurePiece.class)
public abstract class StructureChorusCompatibilityMixin {
    @ModifyExpressionValue(
            method = "<init>(Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePieceSerializationContext;Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;getCompound(Ljava/lang/String;)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag redux$repairSavedChorusFeature(CompoundTag element) {
        if (!element.getString("element_type").equals("minecraft:feature_pool_element")
                || !element.getString("feature").equals("minecraft:chorus_plant")) return element;
        var repaired = element.copy();
        repaired.putString("feature", "minecraft-redux:structure/chorus_plant");
        return repaired;
    }
}
