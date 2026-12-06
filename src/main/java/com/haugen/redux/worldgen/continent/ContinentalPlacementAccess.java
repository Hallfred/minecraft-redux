package com.haugen.redux.worldgen.continent;

import com.haugen.redux.worldgen.AncientRoutes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public interface ContinentalPlacementAccess {
    AncientRoutes redux$ancientRoutes();

    void redux$configureContinentalStructures(ChunkGenerator generator, RegistryAccess registries,
                                              StructureTemplateManager templates, LevelHeightAccessor heights);
}
