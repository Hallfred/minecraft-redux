package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureClearance;
import com.haugen.redux.worldgen.LandscapeBiomes;
import com.haugen.redux.worldgen.continent.ContinentalPlacementAccess;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ChunkGenerator.class)
public abstract class StructureDecorationMixin {
    @WrapMethod(method = "applyBiomeDecoration")
    private void redux$reserveStructures(WorldGenLevel world, ChunkAccess chunk, StructureManager manager, Operation<Void> original) {
        try (var biomes = LandscapeBiomes.begin(world, (ChunkGenerator) (Object) this);
             var ignored = StructureClearance.begin(world, chunk.getPos(), manager)) {
            if (world instanceof net.minecraft.server.level.WorldGenRegion region
                    && (Object) this instanceof net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator
                    && world.getLevel().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                com.haugen.redux.worldgen.LandscapeTerrain.sealWaterline(region, chunk);
                if (manager.shouldGenerateStructures() && !chunk.isUpgrading()) {
                    var placement = (ContinentalPlacementAccess) world.getLevel().getChunkSource().getGeneratorState();
                    var routes = placement.redux$ancientRoutes();
                    if (routes != null) routes.pave(region, chunk);
                }
            }
            original.call(world, chunk, manager);
        }
    }
}
