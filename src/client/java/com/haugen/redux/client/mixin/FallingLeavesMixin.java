package com.haugen.redux.client.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Block.class)
abstract class FallingLeavesMixin {
    @Inject(method = "animateTick", at = @At("TAIL"))
    private void redux$fallingLeaves(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!state.is(BlockTags.LEAVES) || state.is(Blocks.CHERRY_LEAVES)
                || random.nextInt(60) != 0 || !level.isEmptyBlock(pos.below())) return;
        level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, state),
                pos.getX() + random.nextDouble(), pos.getY() - 0.06, pos.getZ() + random.nextDouble(), 0, 0, 0);
    }
}
