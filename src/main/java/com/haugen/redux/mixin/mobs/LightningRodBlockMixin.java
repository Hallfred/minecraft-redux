package com.haugen.redux.mixin.mobs;

import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.CopperGolemEntity;
import com.haugen.redux.entity.ai.brain.CopperGolemBrain;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.pose.FriendsAndFoesEntityPose;
import com.haugen.redux.registry.FriendsAndFoesEntityTypes;
import com.haugen.redux.registry.FriendsAndFoesSoundEvents;
import com.haugen.redux.util.CopperGolemBuildPatternPredicates;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

@Mixin(value = LightningRodBlock.class, priority = 1001)
public abstract class LightningRodBlockMixin {
    @Unique
    @Nullable
    private BlockPattern friendsandfoes_copperGolemPattern;

    @Inject(method = "onPlace", at = @At("HEAD"))
    private void friendsandfoes_onBlockAdded(
            BlockState state,
            Level world,
            BlockPos pos,
            BlockState oldState,
            boolean notify,
            CallbackInfo ci
    ) {
        if (!oldState.is(state.getBlock())) {
            this.friendsandfoes_tryToSpawnCopperGolem(
                    world,
                    pos
            );
        }
    }

    @Unique
    private void friendsandfoes_tryToSpawnCopperGolem(
            Level world,
            BlockPos pos
    ) {
        if (!FriendsAndFoes.getConfig().enableCopperGolem) {
            return;
        }

        BlockPattern.BlockPatternMatch patternSearchResult = this.friendsandfoes_getCopperGolemPattern().find(world, pos);

        if (patternSearchResult == null) {
            return;
        }

        BlockState headBlockState = patternSearchResult.getBlock(0, 1, 0).getState();
        BlockState bodyBlockState = patternSearchResult.getBlock(0, 2, 0).getState();

        WeatheringCopper.WeatherState bodyOxidationLevel;

        if (bodyBlockState.is(Blocks.WAXED_COPPER_BLOCK)) {
            bodyOxidationLevel = WeatheringCopper.WeatherState.UNAFFECTED;
        } else if (bodyBlockState.is(Blocks.WAXED_WEATHERED_COPPER)) {
            bodyOxidationLevel = WeatheringCopper.WeatherState.WEATHERED;
        } else if (bodyBlockState.is(Blocks.WAXED_EXPOSED_COPPER)) {
            bodyOxidationLevel = WeatheringCopper.WeatherState.EXPOSED;
        } else if (bodyBlockState.is(Blocks.WAXED_OXIDIZED_COPPER)) {
            bodyOxidationLevel = WeatheringCopper.WeatherState.OXIDIZED;
        } else {
            bodyOxidationLevel = ((WeatheringCopperFullBlock) bodyBlockState.getBlock()).getAge();
        }


        CarvedPumpkinBlock.clearPatternBlocks(world, patternSearchResult);

        BlockPos cachedBlockPosition = patternSearchResult.getBlock(0, 2, 0).getPos();
        float copperGolemYaw = headBlockState.getValue(CarvedPumpkinBlock.FACING).toYRot();

        CopperGolemEntity copperGolem = FriendsAndFoesEntityTypes.COPPER_GOLEM.get().create(world);

        assert copperGolem != null;
        copperGolem.setPos(
                (double) cachedBlockPosition.getX() + 0.5D,
                (double) cachedBlockPosition.getY() + 0.05D,
                (double) cachedBlockPosition.getZ() + 0.5D
        );
        copperGolem.setSpawnYaw(copperGolemYaw);
        copperGolem.setOxidationLevel(bodyOxidationLevel);

        if (bodyOxidationLevel == WeatheringCopper.WeatherState.OXIDIZED) {
            ArrayList<FriendsAndFoesEntityPose> possiblePoses = new ArrayList<>() {{
                add(FriendsAndFoesEntityPose.SPIN_HEAD);
                add(FriendsAndFoesEntityPose.PRESS_BUTTON_UP);
                add(FriendsAndFoesEntityPose.PRESS_BUTTON_DOWN);
            }};
            int randomPoseIndex = copperGolem.getRandom().nextInt(possiblePoses.size());
            FriendsAndFoesEntityPose randomPose = possiblePoses.get(randomPoseIndex);
            copperGolem.setEntityPose(randomPose);
            AnimationHolder animation = copperGolem.getAnimationByPose();

            if (animation != null) {
                int keyFrameAnimationLengthInTicks = animation.get().lengthInTicks();
                int randomKeyframeAnimationTick = copperGolem.getRandom().nextIntBetweenInclusive(keyFrameAnimationLengthInTicks / 6, keyFrameAnimationLengthInTicks - (keyFrameAnimationLengthInTicks / 6));
                copperGolem.setCurrentAnimationTick(randomKeyframeAnimationTick);
            }
        } else {
            copperGolem.setIsWaxed(this.friendsandfoes_isCopperBlockWaxed(bodyBlockState));
        }

        CopperGolemBrain.setSpinHeadCooldown(copperGolem);
        CopperGolemBrain.setPressButtonCooldown(copperGolem);

        world.addFreshEntity(copperGolem);
        copperGolem.playSound(FriendsAndFoesSoundEvents.ENTITY_COPPER_GOLEM_SPAWN.get(), 1.0F, copperGolem.getVoicePitch());

        for (ServerPlayer serverPlayerEntity : world.getEntitiesOfClass(
                ServerPlayer.class,
                copperGolem.getBoundingBox().inflate(5.0D)
        )) {
            CriteriaTriggers.SUMMONED_ENTITY.trigger(serverPlayerEntity, copperGolem);
        }

        CarvedPumpkinBlock.updatePatternBlocks(world, patternSearchResult);
    }

    @Unique
    private BlockPattern friendsandfoes_getCopperGolemPattern() {
        if (this.friendsandfoes_copperGolemPattern == null) {
            this.friendsandfoes_copperGolemPattern = BlockPatternBuilder.start()
                    .aisle("|", "^", "#")
                    .where('|', BlockInWorld.hasState(CopperGolemBuildPatternPredicates.IS_COPPER_GOLEM_LIGHTNING_ROD_PREDICATE))
                    .where('^', BlockInWorld.hasState(CopperGolemBuildPatternPredicates.IS_GOLEM_HEAD_PREDICATE))
                    .where('#', BlockInWorld.hasState(CopperGolemBuildPatternPredicates.IS_COPPER_GOLEM_BODY_PREDICATE))
                    .build();
        }

        return this.friendsandfoes_copperGolemPattern;
    }

    @Unique
    private boolean friendsandfoes_isCopperBlockWaxed(
            BlockState blockState
    ) {
        return blockState.is(Blocks.WAXED_COPPER_BLOCK)
                || blockState.is(Blocks.WAXED_WEATHERED_COPPER)
                || blockState.is(Blocks.WAXED_EXPOSED_COPPER)
                || blockState.is(Blocks.WAXED_OXIDIZED_COPPER);
    }

}
