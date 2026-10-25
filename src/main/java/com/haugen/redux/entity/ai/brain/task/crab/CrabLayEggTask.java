package com.haugen.redux.entity.ai.brain.task.crab;

import com.haugen.redux.entity.CrabEntity;
import com.haugen.redux.registry.FriendsAndFoesBlocks;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import com.haugen.redux.registry.ReduxSoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.TurtleEggBlock;

import java.util.Map;

public final class CrabLayEggTask extends Behavior<CrabEntity> {
    private final static float WITHING_DISTANCE = 2.0F;

    public CrabLayEggTask() {
        super(
                Map.of(
                        FriendsAndFoesMemoryModuleTypes.CRAB_HAS_EGG.get(), MemoryStatus.VALUE_PRESENT,
                        FriendsAndFoesMemoryModuleTypes.CRAB_BURROW_POS.get(), MemoryStatus.VALUE_PRESENT
                ), 100
        );
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, CrabEntity crab) {
        return crab.getBurrowSpotPos() != null
                && crab.isBurrowSpotAccessible(crab.getBurrowSpotPos().pos())
                && crab.getBurrowSpotPos().pos().closerToCenterThan(crab.position(), WITHING_DISTANCE)
                && !crab.getNavigation().isInProgress();
    }

    @Override
    protected void start(ServerLevel world, CrabEntity crab, long time) {
    }

    @Override
    protected boolean canStillUse(ServerLevel world, CrabEntity crab, long time) {
        return true;
    }

    @Override
    protected void tick(ServerLevel world, CrabEntity crab, long time) {
        var burrowSpotPos = crab.getBurrowSpotPos();

        if (burrowSpotPos == null || time % 5 != 0) {
            return;
        }

        // TODO animation
        world.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, burrowSpotPos.pos(), Block.getId(world.getBlockState(burrowSpotPos.pos().below())));
    }

    @Override
    protected void stop(ServerLevel world, CrabEntity crab, long time) {
        var burrowSpotPos = crab.getBurrowSpotPos();

        if (burrowSpotPos != null) {
            world.playSound(null, burrowSpotPos.pos(), ReduxSoundEvents.ENTITY_CRAB_LAY_EGG.get(), SoundSource.BLOCKS, 0.3f, 0.9f + world.getRandom().nextFloat() * 0.2f);
            world.setBlock(burrowSpotPos.pos(), FriendsAndFoesBlocks.CRAB_EGG.get().defaultBlockState().setValue(TurtleEggBlock.EGGS, crab.getRandom().nextInt(4) + 1), Block.UPDATE_ALL);
        }

        crab.setHasEgg(false);
        crab.setInLoveTime(600);
        crab.getBrain().eraseMemory(FriendsAndFoesMemoryModuleTypes.CRAB_BURROW_POS.get());
    }
}
