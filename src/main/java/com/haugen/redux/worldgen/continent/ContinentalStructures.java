package com.haugen.redux.worldgen.continent;

import com.haugen.redux.worldgen.StructureTerrain;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Additional geography constraints; the existing biome tags and terrain checks still apply. */
public final class ContinentalStructures {
    public static boolean allows(Structure structure, Structure.GenerationContext context) {
        var model = ContinentalDensity.model(context.randomState());
        if (model == null) return true;
        var sample = model.sample(context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ());
        var id = context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure);
        if (id == null) return true;
        var site = StructureTerrain.site(id, structure);
        if (site == StructureTerrain.Site.VILLAGE)
            return sample.continentalness() > 0 && sample.temperature() > -0.2 && sample.temperature() < 0.75
                    && sample.mountains() < 0.22;
        if (id.getPath().equals("illager_manor"))
            return sample.temperature() > -0.2 && sample.temperature() < 0.45 && sample.humidity() > 0.1
                    && sample.mainlandDistance() > 200;
        if (id.getPath().equals("ancient_city"))
            return sample.continent().centerZ() < context.chunkPos().getMiddleBlockZ() && sample.mountains() > 0.35;
        // Strongholds are deliberately not filtered a second time: their unique mainland site is progression-critical.
        return true;
    }
    private ContinentalStructures() {}
}
