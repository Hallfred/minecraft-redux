package com.haugen.redux.client.mobs.util;

import com.haugen.redux.mobs.init.FriendsAndFoesItems;
import com.haugen.redux.mobs.init.FriendsAndFoesParticleTypes;
import com.haugen.redux.mobs.network.packet.TotemEffectPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;

public final class TotemEffects {
    private TotemEffects() {
    }

    public static void handle(TotemEffectPacket packet) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        var entity = client.level.getEntity(packet.entityId());
        if (entity == null) {
            return;
        }
        var item = packet.item();
        if (item != FriendsAndFoesItems.TOTEM_OF_FREEZING.get()
                && item != FriendsAndFoesItems.TOTEM_OF_ILLUSION.get()) {
            return;
        }
        client.particleEngine.createTrackingEmitter(entity, FriendsAndFoesParticleTypes.TOTEM_OF_FREEZING.get(), 30);
        client.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), SoundEvents.TOTEM_USE,
                entity.getSoundSource(), 1.0F, 1.0F, false);
        if (entity == client.player) {
            client.gameRenderer.displayItemActivation(item.getDefaultInstance());
        }
    }
}
