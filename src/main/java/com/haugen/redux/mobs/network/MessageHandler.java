package com.haugen.redux.mobs.network;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.mobs.network.packet.EntityAnimationsSyncPacket;
import com.haugen.redux.mobs.network.packet.MoobloomVariantsSyncPacket;
import com.haugen.redux.mobs.network.packet.TotemEffectPacket;
import com.teamresourceful.resourcefullib.common.network.Network;

public final class MessageHandler
{
	public static final Network DEFAULT_CHANNEL = new Network(FriendsAndFoes.makeID("networking"), 1);

	public static void init() {
		DEFAULT_CHANNEL.register(MoobloomVariantsSyncPacket.TYPE);
		DEFAULT_CHANNEL.register(EntityAnimationsSyncPacket.TYPE);
		DEFAULT_CHANNEL.register(TotemEffectPacket.TYPE);
	}
}
