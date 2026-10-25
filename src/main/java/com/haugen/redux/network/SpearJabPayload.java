package com.haugen.redux.network;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Requests an attack; the server chooses targets and validates the equipped weapon and cooldown.
 */
public record SpearJabPayload() implements CustomPacketPayload {
    public static final Type<SpearJabPayload> TYPE = new Type<>(MinecraftRedux.id("spear_jab"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpearJabPayload> CODEC = StreamCodec.unit(new SpearJabPayload());

    @Override
    public Type<SpearJabPayload> type() {
        return TYPE;
    }
}
