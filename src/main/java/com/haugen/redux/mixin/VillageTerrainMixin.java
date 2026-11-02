package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.VillagePlacement;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(JigsawStructure.class)
public abstract class VillageTerrainMixin {
    @Shadow @Final private Holder<StructureTemplatePool> startPool;

    @Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void redux$preferFlatVillageSites(Structure.GenerationContext context,
                                            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        if (startPool.unwrapKey().filter(key -> VillagePlacement.isVillagePool(key.location())).isPresent()
                && !VillagePlacement.hasFlatTerrain(context)) cir.setReturnValue(Optional.empty());
    }
}
