package com.haugen.redux.network;

import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.network.packet.EntityAnimationsSyncPacket;
import com.haugen.redux.network.packet.MoobloomVariantsSyncPacket;
import com.haugen.redux.network.packet.TotemEffectPacket;
import com.teamresourceful.resourcefullib.common.network.Network;

public final class MessageHandler {
    public static final Network DEFAULT_CHANNEL = new Network(FriendsAndFoes.makeID("networking"), 1);

    public static void init() {
        DEFAULT_CHANNEL.register(MoobloomVariantsSyncPacket.TYPE);
        DEFAULT_CHANNEL.register(EntityAnimationsSyncPacket.TYPE);
        DEFAULT_CHANNEL.register(TotemEffectPacket.TYPE);
    }
}
