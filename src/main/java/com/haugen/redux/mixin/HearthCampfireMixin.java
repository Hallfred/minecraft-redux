package com.haugen.redux.mixin;

import com.haugen.redux.content.hearth.Hearth;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CampfireBlockEntity.class)
public abstract class HearthCampfireMixin {
    @Unique private static final long PROTOTYPE_MATURATION_TICKS = 24_000;
    @Unique private static final int AGE_SAVE_INTERVAL = 200;
    @Unique private long redux$hearthAgeTicks;

    @Inject(method = "placeFood", at = @At("HEAD"), cancellable = true)
    private void redux$requireHearthForClay(LivingEntity entity, ItemStack stack, int time, CallbackInfoReturnable<Boolean> cir) {
        CampfireBlockEntity campfire = (CampfireBlockEntity) (Object) this;
        var level = campfire.getLevel();
        if (stack.is(Items.CLAY_BALL) && (level == null || !Hearth.isValid(level, campfire.getBlockPos())))
            cir.setReturnValue(false);
    }

    @WrapOperation(
            method = "cookTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z")
    )
    private static boolean redux$pauseClayCooking(
            ItemStack stack,
            Operation<Boolean> original,
            @Local(argsOnly = true) Level level,
            @Local(argsOnly = true) BlockPos pos
    ) {
        return (stack.is(Items.CLAY_BALL) && !Hearth.isValid(level, pos)) || original.call(stack);
    }

    @Inject(method = "cookTick", at = @At("TAIL"))
    private static void redux$ageHearth(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire, CallbackInfo ci) {
        if (level.isClientSide || !Hearth.isValid(level, pos)) return;

        HearthCampfireMixin hearth = (HearthCampfireMixin) (Object) campfire;
        if (hearth.redux$hearthAgeTicks < PROTOTYPE_MATURATION_TICKS) {
            hearth.redux$hearthAgeTicks++;
            if (hearth.redux$hearthAgeTicks % AGE_SAVE_INTERVAL == 0
                    || hearth.redux$hearthAgeTicks == PROTOTYPE_MATURATION_TICKS) {
                campfire.setChanged();
            }
        }

        if (hearth.redux$hearthAgeTicks >= PROTOTYPE_MATURATION_TICKS
                && level instanceof ServerLevel serverLevel && level.getGameTime() % 40 == 0) {
            serverLevel.sendParticles(ParticleTypes.ASH, pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5,
                    1, 0.12, 0.08, 0.12, 0.005);
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void redux$saveHearthAge(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        tag.putLong("reduxHearthAgeTicks", redux$hearthAgeTicks);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void redux$loadHearthAge(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        redux$hearthAgeTicks = Math.max(0, tag.getLong("reduxHearthAgeTicks"));
    }
}