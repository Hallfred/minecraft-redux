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
        if (id.equals(com.haugen.redux.MinecraftRedux.id("illager_manor")))
            return isManorRegion(sample);
        if (id.getPath().equals("ancient_city"))
            return sample.continent().centerZ() < context.chunkPos().getMiddleBlockZ() && sample.mountains() > 0.35;
        // Strongholds are deliberately not filtered a second time: their unique mainland site is progression-critical.
        return true;
    }

    public static boolean isManorRegion(ContinentalModel.Sample sample) {
        return sample.temperature() > -0.5 && sample.temperature() < 0.55
                && sample.mainlandDistance() > 200 && sample.continentalness() > 0;
    }

    private ContinentalStructures() {}
}
