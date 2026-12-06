package com.haugen.redux.worldgen.continent;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public interface ContinentalPlacementAccess {
    void redux$configureContinentalStructures(ChunkGenerator generator, RegistryAccess registries,
                                              StructureTemplateManager templates, LevelHeightAccessor heights);
}
