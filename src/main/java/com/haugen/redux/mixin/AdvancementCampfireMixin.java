package com.haugen.redux.mixin;

import com.haugen.redux.advancement.ReduxAdvancements;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(CampfireBlockEntity.class)
public abstract class AdvancementCampfireMixin {
    @Unique private final UUID[] redux$cooks = new UUID[4];
    @Unique private int redux$placingSlot;

    @Inject(method = "placeFood", at = @At("HEAD"))
    private void redux$rememberSlot(LivingEntity entity, ItemStack stack, int time, CallbackInfoReturnable<Boolean> ci) {
        redux$placingSlot = -1;
        var items = ((CampfireBlockEntity) (Object) this).getItems();
        for (int i = 0; i < items.size(); i++) if (items.get(i).isEmpty()) { redux$placingSlot = i; break; }
    }

    @Inject(method = "placeFood", at = @At("RETURN"))
    private void redux$rememberCook(LivingEntity entity, ItemStack stack, int time, CallbackInfoReturnable<Boolean> ci) {
        if (ci.getReturnValue() && redux$placingSlot >= 0) redux$cooks[redux$placingSlot] = entity instanceof ServerPlayer player ? player.getUUID() : null;
    }

    @WrapOperation(method = "cookTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Containers;dropItemStack(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V"))
    private static void redux$cooked(Level level, double x, double y, double z, ItemStack result,
                                      Operation<Void> original, @Local(argsOnly = true) CampfireBlockEntity campfire,
                                      @Local(ordinal = 0) int slot) {
        var self = (AdvancementCampfireMixin) (Object) campfire;
        if (ReduxAdvancements.isCookedFish(result) && level instanceof ServerLevel serverLevel && self.redux$cooks[slot] != null) {
            var player = serverLevel.getServer().getPlayerList().getPlayer(self.redux$cooks[slot]);
            if (player != null) ReduxAdvancements.award(player, "delicious_fish");
        }
        self.redux$cooks[slot] = null;
        original.call(level, x, y, z, result);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void redux$saveCooks(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        for (int i = 0; i < redux$cooks.length; i++) if (redux$cooks[i] != null) tag.putUUID("ReduxCook" + i, redux$cooks[i]);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void redux$loadCooks(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        for (int i = 0; i < redux$cooks.length; i++) redux$cooks[i] = tag.hasUUID("ReduxCook" + i) ? tag.getUUID("ReduxCook" + i) : null;
    }
}
