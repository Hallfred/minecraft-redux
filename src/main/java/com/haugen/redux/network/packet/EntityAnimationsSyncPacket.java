package com.haugen.redux.network.packet;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationParser;
import com.haugen.redux.event.lifecycle.DatapackSyncEvent;
import com.haugen.redux.network.MessageHandler;
import com.mojang.serialization.DataResult;
import com.teamresourceful.resourcefullib.common.network.Packet;
import com.teamresourceful.resourcefullib.common.network.base.ClientboundPacketType;
import com.teamresourceful.resourcefullib.common.network.base.PacketType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import io.netty.buffer.Unpooled;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

public record EntityAnimationsSyncPacket(
        Map<ResourceLocation, AnimationDefinition> entityAnimations) implements Packet<EntityAnimationsSyncPacket> {
    public static final ResourceLocation ID = MinecraftRedux.id("entity_animations_sync_packet");
    public static final ClientboundPacketType<EntityAnimationsSyncPacket> TYPE = new EntityAnimationsSyncPacket.Handler();
    private static WeakReference<Map<ResourceLocation, AnimationDefinition>> encodedSnapshot = new WeakReference<>(null);
    private static byte[] encodedBytes;

    public EntityAnimationsSyncPacket {
        // Loader snapshots are already immutable; other callers get the same guarantee.
        entityAnimations = Map.copyOf(entityAnimations);
    }

    public static synchronized void clearEncodedCache() {
        encodedSnapshot.clear();
        encodedBytes = null;
    }

    static synchronized byte[] encodedPayload(EntityAnimationsSyncPacket packet) {
        if (encodedBytes != null && encodedSnapshot.get() == packet.entityAnimations()) return encodedBytes;
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeNbt(Handler.encodeNbt(packet));
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            encodedBytes = bytes;
            // Keep at most one payload, without retaining obsolete animation definitions after reload.
            encodedSnapshot = new WeakReference<>(packet.entityAnimations());
            return bytes;
        } finally {
            buffer.release();
        }
    }

    public static void sendToClient(DatapackSyncEvent event) {
        MessageHandler.DEFAULT_CHANNEL.sendToPlayer(new EntityAnimationsSyncPacket(AnimationLoader.INSTANCE.getAnimations()), event.player());
    }

    @Override
    public PacketType<EntityAnimationsSyncPacket> type() {
        return TYPE;
    }

    public static class Handler implements ClientboundPacketType<EntityAnimationsSyncPacket> {
        @Override
        public ResourceLocation id() {
            return ID;
        }

        @Override
        public Runnable handle(final EntityAnimationsSyncPacket packet) {
            return () -> AnimationLoader.CLIENT.apply(packet.entityAnimations());
        }

        public EntityAnimationsSyncPacket decode(final RegistryFriendlyByteBuf buf) {
            Map<ResourceLocation, AnimationDefinition> parsedEntityAnimations = new HashMap<>();

            CompoundTag data = buf.readNbt();

            if (data == null) {
                MinecraftRedux.LOGGER.error("Entity Animation packet is empty");
                return new EntityAnimationsSyncPacket(parsedEntityAnimations);
            }

            ListTag entityAnimations = data.getList("entity_animations", Tag.TAG_COMPOUND);
            if (entityAnimations.size() > AnimationLoader.MAX_ANIMATIONS)
                throw new io.netty.handler.codec.DecoderException("Too many entity animations");

            for (int i = 0; i < entityAnimations.size(); i++) {

                CompoundTag entityAnimation = entityAnimations.getCompound(i);

                Tag resourceLocationTag = entityAnimation.get("resource_location");
                Tag animationDefinitionTag = entityAnimation.get("animation_definition");

                if (resourceLocationTag == null || animationDefinitionTag == null) {
                    MinecraftRedux.LOGGER.error("Entity Animation packet is invalid");
                    continue;
                }

                // Parse using NbtOps and actual NBT tags
                DataResult<ResourceLocation> parsedResourceLocation = ResourceLocation.CODEC.parse(NbtOps.INSTANCE, resourceLocationTag);
                parsedResourceLocation.error().ifPresent(error ->
                        MinecraftRedux.LOGGER.error("Failed to parse Resource Location packet entry: {}", error.message())
                );

                DataResult<AnimationDefinition> parsedAnimationDefinition = AnimationParser.CODEC.parse(NbtOps.INSTANCE, animationDefinitionTag);
                parsedAnimationDefinition.error().ifPresent(error ->
                        MinecraftRedux.LOGGER.error("Failed to parse Animation Definition packet entry: {}", error.message())
                );

                parsedResourceLocation.result().ifPresent(validResourceLocation ->
                        parsedAnimationDefinition.result().ifPresent(validAnimationDefinition ->
                                parsedEntityAnimations.put(validResourceLocation, validAnimationDefinition)
                        )
                );
            }

            return new EntityAnimationsSyncPacket(parsedEntityAnimations);
        }

        public void encode(final EntityAnimationsSyncPacket packet, final RegistryFriendlyByteBuf buf) {
            buf.writeBytes(encodedPayload(packet));
        }

        private static CompoundTag encodeNbt(EntityAnimationsSyncPacket packet) {
            CompoundTag data = new CompoundTag();
            ListTag entityAnimationsList = new ListTag();

            for (Map.Entry<ResourceLocation, AnimationDefinition> entry : packet.entityAnimations().entrySet()) {
                CompoundTag animationEntry = new CompoundTag();

                animationEntry.putString("resource_location", entry.getKey().toString());

                DataResult<Tag> encodedDefinition = AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, entry.getValue());
                encodedDefinition.error().ifPresent(error ->
                        MinecraftRedux.LOGGER.error("Failed to encode Animation Definition for {}: {}", entry.getKey(), error.message())
                );

                encodedDefinition.result().ifPresent(tag ->
                        animationEntry.put("animation_definition", tag)
                );

                entityAnimationsList.add(animationEntry);
            }

            data.put("entity_animations", entityAnimationsList);
            return data;
        }
    }
}
