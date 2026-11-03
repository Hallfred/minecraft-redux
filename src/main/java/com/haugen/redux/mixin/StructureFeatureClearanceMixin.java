package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureClearance;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ConfiguredFeature.class)
public abstract class StructureFeatureClearanceMixin {
    @WrapMethod(method = "place")
    private boolean redux$keepFeatureOriginsClear(WorldGenLevel world, ChunkGenerator generator, RandomSource random, BlockPos pos,
                                                  Operation<Boolean> original) {
        var feature = (ConfiguredFeature<?, ?>) (Object) this;
        if (StructureClearance.blocksOrigin(world,pos,feature)) return false;
        return StructureClearance.treeFeature(world,feature,()->original.call(world,generator,random,pos));
    }
}
