package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AgeableMob.class)
abstract class FarmAnimalVariantMixin implements FarmAnimalVariant.Carrier {
    @Unique
    private static final EntityDataAccessor<Byte> REDUX_FARM_VARIANT =
            SynchedEntityData.defineId(AgeableMob.class, EntityDataSerializers.BYTE);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void redux$defineVariant(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(REDUX_FARM_VARIANT, (byte) 0);
    }

    @Inject(method = "finalizeSpawn", at = @At("TAIL"))
    private void redux$chooseClimateVariant(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                            SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> cir) {
        AgeableMob animal = redux$animal();
        if (FarmAnimalVariant.supports(animal.getType()) && reason != MobSpawnType.BREEDING) {
            redux$setFarmVariant(FarmAnimalVariant.forBiome(level.getBiome(animal.blockPosition()).value()));
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void redux$writeVariant(CompoundTag tag, CallbackInfo ci) {
        if (FarmAnimalVariant.supports(redux$animal().getType())) tag.putByte("ReduxFarmVariant", (byte) redux$farmVariant().ordinal());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void redux$readVariant(CompoundTag tag, CallbackInfo ci) {
        if (FarmAnimalVariant.supports(redux$animal().getType())) {
            redux$setFarmVariant(FarmAnimalVariant.fromId(tag.getByte("ReduxFarmVariant")));
        }
    }

    @Override
    public FarmAnimalVariant redux$farmVariant() {
        return FarmAnimalVariant.fromId(redux$animal().getEntityData().get(REDUX_FARM_VARIANT));
    }

    @Override
    public void redux$setFarmVariant(FarmAnimalVariant variant) {
        redux$animal().getEntityData().set(REDUX_FARM_VARIANT, (byte) variant.ordinal());
    }

    @Unique
    private AgeableMob redux$animal() {
        return (AgeableMob) (Object) this;
    }
}
