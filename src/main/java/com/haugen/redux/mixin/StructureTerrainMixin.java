package com.haugen.redux.mixin;

import com.haugen.redux.MinecraftRedux;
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
        var structure = (Structure) (Object) this;
        if (!com.haugen.redux.worldgen.continent.ContinentalStructures.allows(structure, context)) return Optional.empty();
        var result = StructureTerrain.validate(structure, context, candidate);
        if (result.isPresent() || structure.biomes().size() == 0
                || !(structure instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure jigsaw)) return result;
        var registry = context.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        var site = StructureTerrain.site(registry.getKey(structure), structure);
        if (site == StructureTerrain.Site.MANOR
                && registry.get(MinecraftRedux.id("illager_manor_compact"))
                instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure compact) {
            var retry = new Structure.GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(),
                    context.randomState(), context.structureTemplateManager(), context.seed(), context.chunkPos(),
                    context.heightAccessor(), context.validBiome());
            var fallback = compact.findGenerationPoint(retry);
            return StructureTerrain.validate(structure, retry, fallback);
        }
        if (site != StructureTerrain.Site.VILLAGE
                || !com.haugen.redux.worldgen.VillagePlacement.hasFlatTerrain(context)) return result;
        // One unsuitable wing need not rule out the entire site. Try two further layouts, using
        // the same deterministic chunk RNG and the same terrain/biome checks for every attempt.
        for (int retry = 0; retry < 2 && result.isEmpty(); retry++) {
            result = StructureTerrain.validate(structure,context,jigsaw.findGenerationPoint(context));
        }
        return result;
    }
}
