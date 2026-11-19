package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.CalanchiTerrain;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.OptionalInt;
import java.util.function.Predicate;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(NoiseBasedChunkGenerator.class)
abstract class CalanchiNoiseGeneratorMixin {
    @WrapMethod(method = "createNoiseChunk")
    private NoiseChunk redux$calanchiChunk(ChunkAccess chunk, StructureManager structures, Blender blender,
                                          RandomState state, Operation<NoiseChunk> original) {
        return CalanchiTerrain.withNoise(((NoiseBasedChunkGenerator) (Object) this).getBiomeSource(), state, blender,
                () -> original.call(chunk, structures, blender, state));
    }

    @WrapMethod(method = "iterateNoiseColumn")
    private OptionalInt redux$calanchiColumn(LevelHeightAccessor height, RandomState state, int x, int z,
                                             MutableObject<NoiseColumn> column, Predicate<BlockState> stop,
                                             Operation<OptionalInt> original) {
        return CalanchiTerrain.withNoise(((NoiseBasedChunkGenerator) (Object) this).getBiomeSource(), state, Blender.empty(),
                () -> original.call(height, state, x, z, column, stop));
    }
}
