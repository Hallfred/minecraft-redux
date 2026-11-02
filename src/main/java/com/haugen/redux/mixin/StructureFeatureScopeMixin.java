package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureClearance;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlacedFeature.class)
public abstract class StructureFeatureScopeMixin {
    @WrapMethod(method = "placeWithBiomeCheck")
    private boolean redux$scopeBiomeFeature(WorldGenLevel world, ChunkGenerator generator, RandomSource random, BlockPos pos,
                                            Operation<Boolean> original) {
        return StructureClearance.biomeFeature(() -> original.call(world, generator, random, pos));
    }
}
