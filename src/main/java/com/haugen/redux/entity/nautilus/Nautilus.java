// Adapted from ItsBlackGear/VanillaBackport, branch 1.21.1. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.entity.nautilus;

import com.haugen.redux.content.ocean.NautilusContent;

import com.mojang.serialization.Dynamic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class Nautilus extends AbstractNautilus {
    public Nautilus(EntityType<? extends AbstractNautilus> entityType, Level level) {
        super(entityType, level);
    }
    
    @Override
    protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        return NautilusAi.makeBrain(this.brainProvider().makeBrain(dynamic));
    }
    
    @Override
    protected Brain.Provider<Nautilus> brainProvider() {
        return NautilusAi.brainProvider();
    }
    
    @Override @SuppressWarnings("unchecked")
    public Brain<Nautilus> getBrain() {
        return (Brain<Nautilus>) super.getBrain();
    }
    
    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        Nautilus baby = com.haugen.redux.registry.ReduxEntities.NAUTILUS.create(level);
        if (baby != null && this.isTame()) {
            baby.setOwnerUUID(this.getOwnerUUID());
            baby.setTame(true, true);
        }
        
        return baby;
    }
    
    @Override
    protected void customServerAiStep() {
        ProfilerFiller profiler = this.level().getProfiler();
        profiler.push("nautilusBrain");
        this.getBrain().tick((ServerLevel) this.level(), this);
        profiler.popPush("nautilusActivityUpdate");
        NautilusAi.updateActivity(this);
        profiler.pop();
        super.customServerAiStep();
    }
    
    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        if (this.isBaby()) {
            return this.isUnderWater() ? NautilusContent.BABY_NAUTILUS_AMBIENT.get() : NautilusContent.BABY_NAUTILUS_AMBIENT_ON_LAND.get();
        } else {
            return this.isUnderWater() ? NautilusContent.NAUTILUS_AMBIENT.get() : NautilusContent.NAUTILUS_AMBIENT_ON_LAND.get();
        }
    }
    
    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        if (this.isBaby()) {
            return this.isUnderWater() ? NautilusContent.BABY_NAUTILUS_HURT.get() : NautilusContent.BABY_NAUTILUS_HURT_ON_LAND.get();
        } else {
            return this.isUnderWater() ? NautilusContent.NAUTILUS_HURT.get() : NautilusContent.NAUTILUS_HURT_ON_LAND.get();
        }
    }
    
    @Override
    protected @Nullable SoundEvent getDeathSound() {
        if (this.isBaby()) {
            return this.isUnderWater() ? NautilusContent.BABY_NAUTILUS_DEATH.get() : NautilusContent.BABY_NAUTILUS_DEATH_ON_LAND.get();
        } else {
            return this.isUnderWater() ? NautilusContent.NAUTILUS_DEATH.get() : NautilusContent.NAUTILUS_DEATH_ON_LAND.get();
        }
    }
    
    @Override
    protected @Nullable SoundEvent getDashSound() {
        return this.isUnderWater() ? NautilusContent.NAUTILUS_DASH.get() : NautilusContent.NAUTILUS_DASH_ON_LAND.get();
    }
    
    @Override
    protected @Nullable SoundEvent getDashReadySound() {
        return this.isUnderWater() ? NautilusContent.NAUTILUS_DASH_READY.get() : NautilusContent.NAUTILUS_DASH_READY_ON_LAND.get();
    }
    
    @Override
    protected void playEatingSound() {
        SoundEvent nautilusEatSound = this.isBaby() ? NautilusContent.BABY_NAUTILUS_EAT.get() : NautilusContent.NAUTILUS_EAT.get();
        this.playSound(nautilusEatSound);
    }
    
    @Override
    protected SoundEvent getSwimSound() {
        return this.isBaby() ? NautilusContent.BABY_NAUTILUS_SWIM.get() : NautilusContent.NAUTILUS_SWIM.get();
    }
    
    protected void handleAirSupply(int preTickAirSupply) {
        if (this.isAlive() && !this.isInWater()) {
            this.setAirSupply(preTickAirSupply - 1);
            if (this.getAirSupply() <= -20) {
                this.setAirSupply(0);
                this.hurt(this.damageSources().dryOut(), 2.0F);
            }
        } else {
            this.setAirSupply(300);
        }
    }
    
    @Override
    public void baseTick() {
        int airSupply = this.getAirSupply();
        super.baseTick();
        this.handleAirSupply(airSupply);
    }
    
    @Override
    public boolean canBeLeashed() {
        return !this.isAggravated();
    }
}
