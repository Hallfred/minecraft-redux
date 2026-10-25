package com.haugen.redux.entity.ai.brain.task.glare;

import com.haugen.redux.entity.GlareEntity;
import com.haugen.redux.entity.ai.brain.GlareBrain;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import com.haugen.redux.util.particle.ParticleSpawner;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;

public final class GlareBeGrumpyAtDarkSpotTask extends Behavior<GlareEntity> {
    private static final int MAX_GRUMPY_TICKS = 200;
    private final static float WITHING_DISTANCE = 2.0F;
    private final ParticleOptions particleEffect = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AZALEA.defaultBlockState());
    private int grumpyTicks;

    public GlareBeGrumpyAtDarkSpotTask() {
        super(
                Map.of(
                        FriendsAndFoesMemoryModuleTypes.GLARE_DARK_SPOT_POS.get(), MemoryStatus.VALUE_PRESENT
                ), MAX_GRUMPY_TICKS
        );
    }

    public static boolean canBeGrumpyAtDarkSpot(GlareEntity glare) {
        return GlareTravelToDarkSpotTask.canTravelToDarkSpot(glare)
                && glare.getOwner() != null;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel world, GlareEntity glare) {
        GlobalPos darkSpotPos = glare.getDarkSpotPos();

        if (!GlareBeGrumpyAtDarkSpotTask.canBeGrumpyAtDarkSpot(glare)) return false;
        assert darkSpotPos != null;
        return darkSpotPos.pos().closerToCenterThan(glare.position(), WITHING_DISTANCE);
    }

    @Override
    protected void start(ServerLevel world, GlareEntity glare, long time) {
        this.grumpyTicks = 0;
        glare.setGrumpy(true);
        BehaviorUtils.lookAtEntity(glare, glare.getOwner());
        this.applyGlowToHostileEntities(glare);
    }

    @Override
    protected boolean canStillUse(ServerLevel world, GlareEntity glare, long time) {
        GlobalPos darkSpotPos = glare.getDarkSpotPos();

        if (!GlareBeGrumpyAtDarkSpotTask.canBeGrumpyAtDarkSpot(glare)) return false;
        assert darkSpotPos != null;
        return darkSpotPos.pos().closerToCenterThan(glare.position(), WITHING_DISTANCE);
    }

    protected void tick(ServerLevel world, GlareEntity glare, long time) {
        this.grumpyTicks++;
        BehaviorUtils.lookAtEntity(glare, glare.getOwner());

        if (!glare.isGrumpy()) {
            glare.setGrumpy(true);
        }

        if (grumpyTicks == 10) {
            glare.playGrumpinessSound();
        }

        if (grumpyTicks % 3 == 0 && glare.getRandom().nextBoolean()) {
            glare.playRustleSound();
        }

        if (grumpyTicks % 2 == 0 && glare.getRandom().nextBoolean()) {
            ParticleOptions particleEffect = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AZALEA.defaultBlockState());
            ParticleSpawner.spawnParticles(glare, particleEffect, glare.getRandom().nextIntBetweenInclusive(4, 10), 0.1D);
        }
    }

    @Override
    protected void stop(ServerLevel world, GlareEntity glare, long time) {
        glare.setGrumpy(false);
        glare.getBrain().eraseMemory(FriendsAndFoesMemoryModuleTypes.GLARE_DARK_SPOT_POS.get());
        GlareBrain.setDarkSpotLocatingCooldown(glare);
    }

    private void applyGlowToHostileEntities(GlareEntity glare) {
        AABB box = (new AABB(glare.blockPosition())).inflate(24.0);
        List<Monster> hostileEntities = glare.level().getEntitiesOfClass(Monster.class, box);

        for (Monster hostileEntity : hostileEntities) {
            applyGlowToEntity(hostileEntity);
        }
    }

    private void applyGlowToEntity(Monster entity) {
        entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, MAX_GRUMPY_TICKS));
    }
}
