package com.haugen.redux.network.packet;

import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.network.MessageHandler;
import com.teamresourceful.resourcefullib.common.network.Packet;
import com.teamresourceful.resourcefullib.common.network.base.ClientboundPacketType;
import com.teamresourceful.resourcefullib.common.network.base.PacketType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import java.util.function.Consumer;

public record TotemEffectPacket(Item item, int entityId) implements Packet<TotemEffectPacket>
{
    public static final ResourceLocation ID = FriendsAndFoes.makeID("totem_effect_packet");
    public static final ClientboundPacketType<TotemEffectPacket> TYPE = new TotemEffectPacket.Handler();
    private static Consumer<TotemEffectPacket> clientHandler = packet -> {};

    public static void registerClientHandler(Consumer<TotemEffectPacket> handler) {
        clientHandler = handler;
    }

    public static void sendToClient(Player player, Item totem) {
        TotemEffectPacket totemEffectPacket = new TotemEffectPacket(totem, player.getId());
        MessageHandler.DEFAULT_CHANNEL.sendToPlayer(totemEffectPacket, player);
        MessageHandler.DEFAULT_CHANNEL.sendToAllLoaded(totemEffectPacket, player.level(), player.blockPosition());
    }

    @Override
    public PacketType<TotemEffectPacket> type() {
        return TYPE;
    }

    public static class Handler implements ClientboundPacketType<TotemEffectPacket>
    {
        @Override
        public ResourceLocation id() {
            return ID;
        }

        @Override
        public Runnable handle(final TotemEffectPacket packet) {
            return () -> clientHandler.accept(packet);
        }

        public TotemEffectPacket decode(final RegistryFriendlyByteBuf buf) {

            return new TotemEffectPacket(BuiltInRegistries.ITEM.getHolder(buf.readResourceLocation()).get().value(), buf.readInt());

        }

        public void encode(final TotemEffectPacket packet, final RegistryFriendlyByteBuf buf) {
            buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(packet.item));
            buf.writeInt(packet.entityId);
        }
    }
}