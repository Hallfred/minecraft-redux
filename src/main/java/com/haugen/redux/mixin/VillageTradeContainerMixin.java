package com.haugen.redux.mixin;

import com.haugen.redux.screen.VillageTradeOffers;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantContainer.class)
abstract class VillageTradeContainerMixin implements VillageTradeOffers {
    @Unique private static final int TRUSTED_REPUTATION = 4;
    @Unique private static final int INITIAL_OFFER_LIMIT = 2;
    @Unique private boolean redux$limitedTrade;
    @Unique private MerchantOffers redux$initialOffers;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void redux$setTradeAccess(Merchant merchant, CallbackInfo ci) {
        redux$limitedTrade = merchant instanceof Villager villager
                && merchant.getTradingPlayer() instanceof ServerPlayer player
                && !player.isCreative() && villager.getPlayerReputation(player) < TRUSTED_REPUTATION;
    }

    @Override
    public MerchantOffers redux$offersForCustomer(MerchantOffers offers) {
        if (!redux$limitedTrade) return offers;
        if (redux$initialOffers == null) {
            redux$initialOffers = new MerchantOffers();
            // Share the actual offers so use counts, prices, and restocking remain villager-owned.
            redux$initialOffers.addAll(offers.subList(0, Math.min(INITIAL_OFFER_LIMIT, offers.size())));
        }
        return redux$initialOffers;
    }

    @ModifyExpressionValue(method = "updateSellItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/trading/Merchant;getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;"))
    private MerchantOffers redux$validateAvailableOffers(MerchantOffers offers) {
        return redux$offersForCustomer(offers);
    }
}
