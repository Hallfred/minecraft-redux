// Adapted from VanillaBackport, branch 1.21.1. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.entity.nautilus;

import com.haugen.redux.content.ocean.NautilusContent;

import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

public class ZombieNautilus extends AbstractNautilus {
    private static final EntityDataAccessor<String> DATA_VARIANT_ID = SynchedEntityData.defineId(ZombieNautilus.class, EntityDataSerializers.STRING);
    
    public ZombieNautilus(EntityType<? extends AbstractNautilus> entityType, Level level) {
        super(entityType, level);
    }
    
    public static AttributeSupplier.Builder createAttributes() {
        return AbstractNautilus.createAttributes().add(Attributes.MOVEMENT_SPEED, 1.1F);
    }
    
    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }
    
    @Override
    protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        return ZombieNautilusAi.makeBrain(this.brainProvider().makeBrain(dynamic));
    }
    
    @Override
    protected Brain.Provider<ZombieNautilus> brainProvider() {
        return ZombieNautilusAi.brainProvider();
    }
    
    @Override @SuppressWarnings("unchecked")
    public Brain<ZombieNautilus> getBrain() {
        return (Brain<ZombieNautilus>) super.getBrain();
    }
    
    
    @Override
    protected void customServerAiStep() {
        ProfilerFiller profiler = this.level().getProfiler();
        profiler.push("zombieNautilusBrain");
        this.getBrain().tick((ServerLevel) this.level(), this);
        profiler.popPush("zombieNautilusActivityUpdate");
        ZombieNautilusAi.updateActivity(this);
        profiler.pop();
        super.customServerAiStep();
    }
    
    
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isUnderWater() ? NautilusContent.ZOMBIE_NAUTILUS_AMBIENT.get() : NautilusContent.ZOMBIE_NAUTILUS_AMBIENT_ON_LAND.get();
    }
    
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.isUnderWater() ? NautilusContent.ZOMBIE_NAUTILUS_HURT.get() : NautilusContent.ZOMBIE_NAUTILUS_HURT_ON_LAND.get();
    }
    
    @Override
    protected SoundEvent getDeathSound() {
        return this.isUnderWater() ? NautilusContent.ZOMBIE_NAUTILUS_DEATH.get() : NautilusContent.ZOMBIE_NAUTILUS_DEATH_ON_LAND.get();
    }
    
    @Override
    protected SoundEvent getDashSound() {
        return this.isUnderWater() ? NautilusContent.ZOMBIE_NAUTILUS_DASH.get() : NautilusContent.ZOMBIE_NAUTILUS_DASH_ON_LAND.get();
    }
    
    @Override
    protected SoundEvent getDashReadySound() {
        return this.isUnderWater() ? NautilusContent.ZOMBIE_NAUTILUS_DASH_READY.get() : NautilusContent.ZOMBIE_NAUTILUS_DASH_READY_ON_LAND.get();
    }
    
    @Override
    protected void playEatingSound() {
        this.playSound(NautilusContent.ZOMBIE_NAUTILUS_EAT.get());
    }
    
    @Override
    protected SoundEvent getSwimSound() {
        return NautilusContent.ZOMBIE_NAUTILUS_SWIM.get();
    }
    
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT_ID, "minecraft:temperate");
    }
    
    public String getVariant() {
        return this.entityData.get(DATA_VARIANT_ID);
    }

    public boolean isCoralVariant() {
        return this.getVariant().equals("minecraft:warm");
    }

    public void setVariant(String variant) {
        this.entityData.set(DATA_VARIANT_ID, "minecraft:warm".equals(variant) ? variant : "minecraft:temperate");
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setVariant(compound.getString("variant"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putString("variant", this.getVariant());
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        this.setVariant(level.getBiome(this.blockPosition()).is(NautilusContent.CORAL_ZOMBIE_NAUTILUS_BIOMES)
                ? "minecraft:warm" : "minecraft:temperate");
        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return !this.isAggravated() && !this.isMobControlled();
    }
    
    @Override
    public void setBaby(boolean baby) {
    }
    
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() && this.isAlive() && this.isSunBurnTick()) {
            EquipmentSlot equipmentSlot = EquipmentSlot.BODY;
            ItemStack itemStack = this.getItemBySlot(equipmentSlot);
            if (!itemStack.isEmpty()) {
                if (itemStack.isDamageableItem()) {
                    Item item = itemStack.getItem();
                    itemStack.setDamageValue(itemStack.getDamageValue() + this.random.nextInt(2));
                    if (itemStack.getDamageValue() >= itemStack.getMaxDamage()) {
                        this.onEquippedItemBroken(item, equipmentSlot);
                        this.setItemSlot(equipmentSlot, ItemStack.EMPTY);
                    }
                }
                
            } else {
                this.igniteForSeconds(8.0F);
            }
        }
    }
}
