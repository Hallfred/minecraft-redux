package com.haugen.redux.mixin;

import com.haugen.redux.screen.VillageTradeOffers;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MerchantMenu.class)
abstract class VillageTradeMenuMixin {
    @Shadow @Final private MerchantContainer tradeContainer;

    @ModifyReturnValue(method = "getOffers", at = @At("RETURN"))
    private MerchantOffers redux$selectAvailableOffers(MerchantOffers offers) {
        return ((VillageTradeOffers) tradeContainer).redux$offersForCustomer(offers);
    }
}
