package com.haugen.redux.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerPlayer.class)
abstract class VillageTradePacketMixin {
    @ModifyVariable(method = "sendMerchantOffers", at = @At("HEAD"), argsOnly = true)
    private MerchantOffers redux$sendAvailableOffers(MerchantOffers offers, @Local(argsOnly = true, ordinal = 0) int containerId) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.containerMenu instanceof MerchantMenu menu && menu.containerId == containerId) {
            return menu.getOffers();
        }
        return offers;
    }
}
