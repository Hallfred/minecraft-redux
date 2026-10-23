package com.haugen.redux.mixin;

import com.haugen.redux.content.spear.SpearCombat;
import com.haugen.redux.item.SpearItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class SpearPlayerAttackMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void redux$spearAttack(Entity target, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (player.getMainHandItem().getItem() instanceof SpearItem) {
            if (!player.level().isClientSide()) SpearCombat.jab(player);
            ci.cancel();
        }
    }
}
