package com.haugen.redux.mixin;

import com.haugen.redux.entity.WarmGoat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Goat.class)
abstract class GoatMixin extends Animal implements WarmGoat {
	@Unique
	private static final EntityDataAccessor<Boolean> REDUX_WARM = SynchedEntityData.defineId(GoatMixin.class, EntityDataSerializers.BOOLEAN);

	protected GoatMixin(EntityType<? extends Animal> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean redux$isWarmGoat() {
		return entityData.get(REDUX_WARM);
	}

	@Override
	public void redux$setWarmGoat(boolean warm) {
		entityData.set(REDUX_WARM, warm);
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void redux$defineCoat(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(REDUX_WARM, false);
	}

	@Inject(method = "finalizeSpawn", at = @At("RETURN"))
	private void redux$selectCoat(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
			SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> cir) {
		redux$setWarmGoat(level.getBiome(blockPosition()).is(SPAWNS_WARM_GOATS));
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void redux$saveCoat(CompoundTag tag, CallbackInfo ci) {
		tag.putBoolean(SAVE_KEY, redux$isWarmGoat());
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void redux$loadCoat(CompoundTag tag, CallbackInfo ci) {
		redux$setWarmGoat(tag.getBoolean(SAVE_KEY));
	}

	@Inject(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/animal/goat/Goat;", at = @At("RETURN"))
	private void redux$inheritCoat(ServerLevel level, AgeableMob mate, CallbackInfoReturnable<Goat> cir) {
		Goat child = cir.getReturnValue();
		if (child != null) {
			WarmGoat parent = level.random.nextBoolean() ? this : (WarmGoat)mate;
			((WarmGoat)child).redux$setWarmGoat(parent.redux$isWarmGoat());
		}
	}
}
