package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
public abstract class RemovedTradesMixin {
    @Inject(method = "getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;", at = @At("RETURN"))
    private void redux$removeUnavailableTrades(CallbackInfoReturnable<MerchantOffers> callback) {
        var policy = ReduxContentRemovalPolicy.INSTANCE;
        callback.getReturnValue().removeIf(offer -> policy.removesItem(offer.getResult())
                || policy.removesItem(offer.getBaseCostA()) || policy.removesItem(offer.getCostB())
                || EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult()).keySet().stream()
                        .anyMatch(holder -> holder.is(Enchantments.MENDING)));
    }
}
