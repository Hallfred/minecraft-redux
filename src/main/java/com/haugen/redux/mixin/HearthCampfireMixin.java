package com.haugen.redux.mixin;

import com.haugen.redux.content.hearth.Hearth;
import com.haugen.redux.registry.ReduxItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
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
    private void redux$requireHearth(LivingEntity entity, ItemStack stack, int time, CallbackInfoReturnable<Boolean> cir) {
        CampfireBlockEntity campfire = (CampfireBlockEntity) (Object) this;
        var level = campfire.getLevel();
        if (redux$requiresHearth(stack) && (level == null || !Hearth.isValid(level, campfire.getBlockPos())))
            cir.setReturnValue(false);
    }

    @Inject(method = "cookTick", at = @At("HEAD"))
    private static void redux$checkHearth(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire,
                                         CallbackInfo ci, @Share("validHearth") LocalBooleanRef validHearth) {
        validHearth.set(Hearth.isValid(level, pos));
    }

    @WrapOperation(
            method = "cookTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z")
    )
    private static boolean redux$pauseHearthCooking(
            ItemStack stack,
            Operation<Boolean> original,
            @Share("validHearth") LocalBooleanRef validHearth
    ) {
        return original.call(stack) || !validHearth.get() && redux$requiresHearth(stack);
    }

    @Unique
    private static boolean redux$requiresHearth(ItemStack stack) {
        return stack.is(Items.CLAY_BALL) || stack.is(ItemTags.LOGS_THAT_BURN);
    }

    @WrapOperation(method = "cookTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/Containers;dropItemStack(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V"))
    private static void redux$dropAsh(Level level, double x, double y, double z, ItemStack result,
                                     Operation<Void> original, @Local(argsOnly = true) CampfireBlockEntity campfire,
                                     @Local(ordinal = 0) int slot) {
        original.call(level, x, y, z, result);
        // A log can only reach this point after the Hearth check in the cooking loop.
        if (result.is(Items.CHARCOAL) && campfire.getItems().get(slot).is(ItemTags.LOGS_THAT_BURN)) {
            Containers.dropItemStack(level, x, y, z, new ItemStack(ReduxItems.ASH.get()));
        }
    }

    @Inject(method = "cookTick", at = @At("TAIL"))
    private static void redux$ageHearth(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire,
                                       CallbackInfo ci, @Share("validHearth") LocalBooleanRef validHearth) {
        if (level.isClientSide || !validHearth.get()) return;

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
