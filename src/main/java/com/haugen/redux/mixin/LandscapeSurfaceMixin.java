package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.LandscapeTerrain;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NoiseBasedChunkGenerator.class)
abstract class LandscapeSurfaceMixin {
    @Unique private final LandscapeTerrain redux$terrain = new LandscapeTerrain((NoiseBasedChunkGenerator) (Object) this);

    @Inject(method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V", at = @At("RETURN"))
    private void redux$finishLandformsBeforeDecoration(WorldGenRegion world, StructureManager structures,
                                                      RandomState state, ChunkAccess chunk, CallbackInfo ci) {
        redux$terrain.build(world, structures, chunk);
    }
}
