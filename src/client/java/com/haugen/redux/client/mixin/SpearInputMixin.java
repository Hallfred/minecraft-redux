package com.haugen.redux.client.mixin;

import com.haugen.redux.item.SpearItem;
import com.haugen.redux.network.SpearJabPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class SpearInputMixin {
    @Shadow
    public LocalPlayer player;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void redux$jab(CallbackInfoReturnable<Boolean> cir) {
        if (player == null || !(player.getMainHandItem().getItem() instanceof SpearItem)) return;
        if (player.isSpectator() || player.isUsingItem() || player.getAttackStrengthScale(0) < 1
                || !ClientPlayNetworking.canSend(SpearJabPayload.TYPE)) {
            cir.setReturnValue(false);
            return;
        }
        ClientPlayNetworking.send(new SpearJabPayload());
        player.swing(InteractionHand.MAIN_HAND);
        player.resetAttackStrengthTicker();
        cir.setReturnValue(true);
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void redux$preventMining(boolean held, CallbackInfo ci) {
        if (player != null && player.getMainHandItem().getItem() instanceof SpearItem) ci.cancel();
    }
}
