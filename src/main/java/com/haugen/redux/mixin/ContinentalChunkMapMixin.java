package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.continent.ContinentalPlacementAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkMap.class)
abstract class ContinentalChunkMapMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState(Lnet/minecraft/core/HolderLookup;Lnet/minecraft/world/level/levelgen/RandomState;J)Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"))
    private ChunkGeneratorStructureState redux$configureContinentalStructures(ChunkGenerator generator, HolderLookup<StructureSet> sets,
            RandomState randomState, long seed, Operation<ChunkGeneratorStructureState> original,
            @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) StructureTemplateManager templates) {
        var result = original.call(generator, sets, randomState, seed);
        ((ContinentalPlacementAccess) result).redux$configureContinentalStructures(generator, level.registryAccess(),
                templates, LevelHeightAccessor.create(level.getMinBuildHeight(), level.getHeight()));
        return result;
    }
}
