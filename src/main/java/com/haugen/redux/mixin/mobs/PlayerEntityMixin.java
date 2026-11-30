package com.haugen.redux.mixin.mobs;

import com.haugen.redux.compat.version.VersionedMobEffects;
import com.haugen.redux.network.packet.TotemEffectPacket;
import com.haugen.redux.registry.ReduxItems;
import com.haugen.redux.registry.ReduxTags;
import com.haugen.redux.util.TotemUtil;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;
import java.util.Objects;

@Mixin(Player.class)
public abstract class PlayerEntityMixin extends LivingEntity {
    protected PlayerEntityMixin(EntityType<? extends LivingEntity> entityType, Level world) {
        super(entityType, world);
    }

    @Unique
    @Nullable
    private static ItemStack friendsandfoes$getTotem(ItemStack... itemStacks) {
        return Arrays.stream(itemStacks).filter(Objects::nonNull).toList().stream().findFirst().orElse(null);
    }

    @Unique
    @Nullable
    private static ItemStack friendsandfoes$getTotemFromHands(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack itemStack = player.getItemInHand(hand);

            if (friendsandfoes$isTotem(itemStack)) {
                return itemStack;
            }
        }

        return null;
    }

    @Unique
    private static boolean friendsandfoes$isTotem(ItemStack itemStack) {
        return itemStack.is(ReduxTags.ItemTags.TOTEMS);
    }

    @Shadow
    public abstract @NotNull ItemStack getItemBySlot(EquipmentSlot slot);

    @Inject(at = @At("HEAD"), method = "canEat(Z)Z", cancellable = true)
    private void redux$onlyEatWhileHurt(boolean canAlwaysEat, CallbackInfoReturnable<Boolean> cir) {
        if (!canAlwaysEat) cir.setReturnValue(this.getHealth() < this.getMaxHealth());
    }

    @Inject(
            at = @At("TAIL"),
            method = "tick"
    )
    private void friendsandfoes$addToTick(CallbackInfo ci) {
        this.friendsandfoes$updateWildfireCrown();
    }

    @Unique
    private void friendsandfoes$updateWildfireCrown() {
        ItemStack itemStack = this.getItemBySlot(EquipmentSlot.HEAD);

        if (itemStack.is(ReduxItems.WILDFIRE_CROWN.get()) && (!this.isEyeInFluid(FluidTags.LAVA) && !this.isOnFire())) {
            this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0, false, false, true));
        }
    }

    @Inject(
            at = @At("HEAD"),

            method = "hurt"

    )
    public void friendsandfoes_tryUseTotems(

            DamageSource damageSource,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {
        PlayerEntityMixin entity = this;
        Player player = (Player) (Object) this;

        if (
                player.level() instanceof ServerLevel serverLevel
                        && player.isAlive()
                        && !damageSource.is(DamageTypes.IN_FIRE)
                        && !damageSource.is(DamageTypes.ON_FIRE)
                        && !damageSource.is(DamageTypes.FALL)
                        && !damageSource.is(DamageTypes.FALLING_BLOCK)
                        && damageSource.getEntity() != null
                        && !player.isDeadOrDying()
                        && this.getHealth() <= (this.getMaxHealth() / 2.0F)
        ) {
            ItemStack totemItemStack = friendsandfoes$getTotem(
                    friendsandfoes$getTotemFromHands(player)
            );

            if (totemItemStack != null) {
                if ((Object) this instanceof ServerPlayer) {
                    ServerPlayer serverPlayerEntity = (ServerPlayer) (Entity) this;

                    if (totemItemStack.getItem() == ReduxItems.TOTEM_OF_FREEZING.get()) {
                        serverPlayerEntity.awardStat(Stats.ITEM_USED.get(ReduxItems.TOTEM_OF_FREEZING.get()));
                    } else if (totemItemStack.getItem() == ReduxItems.TOTEM_OF_ILLUSION.get()) {
                        serverPlayerEntity.awardStat(Stats.ITEM_USED.get(ReduxItems.TOTEM_OF_ILLUSION.get()));
                    }

                    CriteriaTriggers.USED_TOTEM.trigger(serverPlayerEntity, totemItemStack);
                }

                Item totemItem = totemItemStack.getItem();
                this.removeAllEffects();
                TotemEffectPacket.sendToClient(player, totemItem);
                totemItemStack.shrink(1);

                if (totemItem == ReduxItems.TOTEM_OF_FREEZING.get()) {
                    TotemUtil.freezeEntities(player, serverLevel);
                    this.addEffect(new MobEffectInstance(VersionedMobEffects.MOVEMENT_SPEED, TotemUtil.POSITIVE_EFFECT_TICKS, 1));
                } else if (totemItem == ReduxItems.TOTEM_OF_ILLUSION.get()) {
                    TotemUtil.createIllusions(player, serverLevel);
                }
            }
        }
    }
}
