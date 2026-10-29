package com.haugen.redux.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;

public final class FoodHud {
    public static void register() {
        HudRenderCallback.EVENT.register((graphics, delta) -> {
            var client = Minecraft.getInstance();
            if (client.player == null || client.options.hideGui || client.player.isSpectator()) return;
            var hunger = client.player.getEffect(MobEffects.HUNGER);
            if (hunger == null || client.level.getDifficulty().getId() < net.minecraft.world.Difficulty.NORMAL.getId()) return;
            var message = Component.translatable("hud.minecraft-redux.hunger", (hunger.getDuration() + 19) / 20);
            graphics.drawString(client.font, message, graphics.guiWidth() / 2 + 10, graphics.guiHeight() - 49, 0x88CC55, true);
        });
    }
    private FoodHud() {}
}
