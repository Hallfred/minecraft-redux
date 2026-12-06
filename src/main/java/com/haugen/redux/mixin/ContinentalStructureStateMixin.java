package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.AncientRoutes;
import com.haugen.redux.worldgen.continent.ContinentalDensity;
import com.haugen.redux.worldgen.continent.ContinentalManorPlacement;
import com.haugen.redux.worldgen.continent.ContinentalOutpostPlacement;
import com.haugen.redux.worldgen.continent.ContinentalPlacementAccess;
import com.haugen.redux.worldgen.continent.ContinentalStrongholds;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGeneratorStructureState.class)
abstract class ContinentalStructureStateMixin implements ContinentalPlacementAccess {
    @Shadow @Final @Mutable private java.util.List<Holder<StructureSet>> possibleStructureSets;
    @Unique private AncientRoutes redux$ancientRoutes;

    @Override
    public AncientRoutes redux$ancientRoutes() {
        return redux$ancientRoutes;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void redux$continentalStrongholds(RandomState state, BiomeSource source, long seed, long ringSeed,
                                              java.util.List<Holder<StructureSet>> sets, CallbackInfo ci) {
        var model = ContinentalDensity.model(state);
        if (model != null) possibleStructureSets = ContinentalStrongholds.replace(sets, model, source, state.sampler());
    }

    @Override
    public void redux$configureContinentalStructures(ChunkGenerator generator, RegistryAccess registries,
                                                     StructureTemplateManager templates, LevelHeightAccessor heights) {
        var state = (ChunkGeneratorStructureState) (Object) this;
        possibleStructureSets = ContinentalManorPlacement.replace(possibleStructureSets, state, generator, registries, templates, heights);
        possibleStructureSets = ContinentalOutpostPlacement.replace(possibleStructureSets, state);
        redux$ancientRoutes = AncientRoutes.create(state, generator, registries, templates, heights);
    }
}
