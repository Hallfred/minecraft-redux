package com.haugen.redux.mixin;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.dye.DyeContent;
import com.haugen.redux.content.dye.SheepWoolDye;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Sheep.class)
abstract class SheepWoolDyeMixin implements SheepWoolDye {
    @Unique
    private static final EntityDataAccessor<String> REDUX_WOOL_DYE =
            SynchedEntityData.defineId(Sheep.class, EntityDataSerializers.STRING);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void redux$defineDye(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(REDUX_WOOL_DYE, "");
    }

    @Override
    public String redux$woolDye() {
        return ((Sheep) (Object) this).getEntityData().get(REDUX_WOOL_DYE);
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void redux$dyeWool(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Sheep sheep = (Sheep) (Object) this;
        var stack = player.getItemInHand(hand);
        var dye = DyeContent.byDye(stack.getItem());
        if (dye == null || !sheep.isAlive() || sheep.isSheared() || dye.name().equals(redux$woolDye())) return;

        sheep.level().playSound(player, sheep, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 1);
        if (!sheep.level().isClientSide) {
            sheep.getEntityData().set(REDUX_WOOL_DYE, dye.name());
            stack.consume(1, player);
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(sheep.level().isClientSide));
    }

    @Inject(method = "setColor", at = @At("TAIL"))
    private void redux$clearExtraDye(DyeColor color, CallbackInfo ci) {
        ((Sheep) (Object) this).getEntityData().set(REDUX_WOOL_DYE, "");
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void redux$saveDye(CompoundTag tag, CallbackInfo ci) {
        if (!redux$woolDye().isEmpty()) tag.putString("ReduxWoolDye", redux$woolDye());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void redux$loadDye(CompoundTag tag, CallbackInfo ci) {
        var dye = DyeContent.byName(tag.getString("ReduxWoolDye"));
        ((Sheep) (Object) this).getEntityData().set(REDUX_WOOL_DYE, dye == null ? "" : dye.name());
    }

    @ModifyArg(method = "shear", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/Sheep;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;I)Lnet/minecraft/world/entity/item/ItemEntity;"),
            index = 0)
    private ItemLike redux$shearDyedWool(ItemLike original) {
        var dye = SheepWoolDye.get((Sheep) (Object) this);
        return dye == null ? original : dye.wool();
    }

    @Inject(method = "getDefaultLootTable", at = @At("HEAD"), cancellable = true)
    private void redux$dropDyedWool(CallbackInfoReturnable<ResourceKey<LootTable>> cir) {
        Sheep sheep = (Sheep) (Object) this;
        var dye = SheepWoolDye.get(sheep);
        if (dye != null && !sheep.isSheared()) {
            cir.setReturnValue(ResourceKey.create(Registries.LOOT_TABLE, MinecraftRedux.id("entities/sheep/" + dye.name())));
        }
    }
}
