package com.haugen.redux.mixin.mobs;

import com.haugen.redux.block.FriendsAndFoesOxidizable;
import com.haugen.redux.registry.tag.FriendsAndFoesTags;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Optional;

@Mixin(LightningBolt.class)
public abstract class LightningEntityMixin extends Entity {
    public LightningEntityMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    @WrapMethod(
            method = "clearCopperOnLightningStrike"
    )
    private static void friendsandfoes$clearCopperOnLightningStrike(
            Level level,
            BlockPos blockPos,
            Operation<Void> original
    ) {
        original.call(level, blockPos);

        BlockState blockState = level.getBlockState(blockPos);
        Block block = blockState.getBlock();

        if (blockState.is(net.minecraft.world.level.block.Blocks.LIGHTNING_ROD) || blockState.is(FriendsAndFoesTags.COPPER_BUTTONS)) {
            level.setBlockAndUpdate(blockPos, FriendsAndFoesOxidizable.getFirst(level.getBlockState(blockPos)));
        }

        if ((block instanceof WeatheringCopper && !blockState.is(net.minecraft.world.level.block.Blocks.LIGHTNING_ROD)) || blockState.is(FriendsAndFoesTags.COPPER_BUTTONS)) {
            BlockPos.MutableBlockPos mutableBlockPos = blockPos.mutable();
            int i = level.random.nextInt(3) + 3;

            for (int j = 0; j < i; ++j) {
                int k = level.random.nextInt(8) + 1;
                friendsandfoes$randomWalkCleaningCopper(level, blockPos, mutableBlockPos, k);
            }

        }
    }

    @Unique
    private static void friendsandfoes$randomWalkCleaningCopper(Level level, BlockPos pos, BlockPos.MutableBlockPos mutable, int steps) {
        mutable.set(pos);

        for (int i = 0; i < steps; ++i) {
            Optional<BlockPos> optional = friendsandfoes$randomStepCleaningCopper(level, mutable);
            if (optional.isEmpty()) {
                break;
            }

            mutable.set(optional.get());
        }

    }

    @Unique
    private static Optional<BlockPos> friendsandfoes$randomStepCleaningCopper(Level level, BlockPos pos) {
        for (BlockPos blockPos : BlockPos.randomInCube(level.random, 10, pos, 1)) {
            BlockState blockState = level.getBlockState(blockPos);
            Block block = blockState.getBlock();

            if (blockState.is(net.minecraft.world.level.block.Blocks.LIGHTNING_ROD) || blockState.is(FriendsAndFoesTags.COPPER_BUTTONS)) {
                FriendsAndFoesOxidizable.getPrevious(blockState).ifPresent((blockStatex) -> level.setBlockAndUpdate(blockPos, blockStatex));
                level.levelEvent(3002, blockPos, -1);
                return Optional.of(blockPos);
            }

            if (block instanceof WeatheringCopper) {
                WeatheringCopper.getPrevious(blockState).ifPresent((blockStatex) -> level.setBlockAndUpdate(blockPos, blockStatex));
                level.levelEvent(3002, blockPos, -1);
                return Optional.of(blockPos);
            }
        }

        return Optional.empty();
    }

    @Shadow
    protected abstract BlockPos getStrikePosition();
}
