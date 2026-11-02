package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureTerrain;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(Structure.class)
public abstract class StructureTerrainMixin {
    @ModifyReturnValue(method = "findValidGenerationPoint", at = @At("RETURN"))
    private Optional<Structure.GenerationStub> redux$requireSuitableTerrain(Optional<Structure.GenerationStub> candidate,
                                                                           Structure.GenerationContext context) {
        return StructureTerrain.validate((Structure) (Object) this, context, candidate);
    }
}
