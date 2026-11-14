package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.continent.ContinentalDensity;
import com.haugen.redux.worldgen.continent.ContinentalStrongholds;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGeneratorStructureState.class)
abstract class ContinentalStructureStateMixin {
    @Shadow @Final @Mutable private java.util.List<Holder<StructureSet>> possibleStructureSets;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void redux$continentalStrongholds(RandomState state, BiomeSource source, long seed, long ringSeed,
                                              java.util.List<Holder<StructureSet>> sets, CallbackInfo ci) {
        var model = ContinentalDensity.model(state);
        if (model != null) possibleStructureSets = ContinentalStrongholds.replace(sets, model, source, state.sampler());
    }
}
