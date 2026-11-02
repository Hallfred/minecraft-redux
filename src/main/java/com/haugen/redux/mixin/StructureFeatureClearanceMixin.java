package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureClearance;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ConfiguredFeature.class)
public abstract class StructureFeatureClearanceMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void redux$keepFeatureOriginsClear(WorldGenLevel world, ChunkGenerator generator, RandomSource random, BlockPos pos,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (StructureClearance.blocksOrigin(world, pos, (ConfiguredFeature<?, ?>) (Object) this)) cir.setReturnValue(false);
    }
}
