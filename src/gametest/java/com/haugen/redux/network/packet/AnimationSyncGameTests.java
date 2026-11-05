package com.haugen.redux.network.packet;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationParser;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.Arrays;
import java.util.HashMap;

public class AnimationSyncGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void animationSyncReusesBytesAndInvalidatesChangedSnapshots(GameTestHelper helper) {
        var definitions = AnimationLoader.INSTANCE.getAnimations();
        helper.assertTrue(!definitions.isEmpty(), "Animation fixtures must be loaded");
        EntityAnimationsSyncPacket.clearEncodedCache();
        try {
            var packet = new EntityAnimationsSyncPacket(definitions);
            byte[] encoded = EntityAnimationsSyncPacket.encodedPayload(packet);
            // Build the former wire format independently of the caching encoder.
            var baseline = new CompoundTag();
            var entries = new ListTag();
            for (var entry : definitions.entrySet()) {
                var item = new CompoundTag();
                item.putString("resource_location", entry.getKey().toString());
                item.put("animation_definition", AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, entry.getValue()).getOrThrow());
                entries.add(item);
            }
            baseline.put("entity_animations", entries);
            var baselineBuffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                baselineBuffer.writeNbt(baseline);
                byte[] baselineBytes = new byte[baselineBuffer.readableBytes()];
                baselineBuffer.readBytes(baselineBytes);
                helper.assertTrue(Arrays.equals(encoded, baselineBytes), "Cached bytes must match the former wire format exactly");
            } finally {
                baselineBuffer.release();
            }
            for (int player = 0; player < 32; player++) {
                helper.assertTrue(encoded == EntityAnimationsSyncPacket.encodedPayload(new EntityAnimationsSyncPacket(definitions)),
                        "Recipients of the same snapshot must reuse its encoded payload");
            }
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            try {
                EntityAnimationsSyncPacket.TYPE.encode(packet, buffer);
                byte[] wire = new byte[buffer.readableBytes()];
                buffer.getBytes(buffer.readerIndex(), wire);
                helper.assertTrue(Arrays.equals(encoded, wire), "Encoding must copy the complete original NBT payload");
                var decoded = EntityAnimationsSyncPacket.TYPE.decode(buffer);
                helper.assertTrue(buffer.readableBytes() == 0 && decoded.entityAnimations().keySet().equals(definitions.keySet()),
                        "The existing packet decoder must consume and recover every animation");
                for (var entry : definitions.entrySet()) {
                    var originalNbt = AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, entry.getValue()).getOrThrow();
                    // Degree/radian and scale conversions already round during a normal codec round trip.
                    var originalDecoded = AnimationParser.CODEC.parse(NbtOps.INSTANCE, originalNbt).getOrThrow();
                    var expected = AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, originalDecoded).getOrThrow();
                    var actual = AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, decoded.entityAnimations().get(entry.getKey())).getOrThrow();
                    helper.assertTrue(expected.equals(actual), "Packet caching must preserve all animation data");
                }
            } finally {
                buffer.release();
            }
            var changed = new HashMap<>(definitions);
            changed.remove(changed.keySet().iterator().next());
            var replacement = new EntityAnimationsSyncPacket(changed);
            changed.clear();
            helper.assertTrue(replacement.entityAnimations().size() == definitions.size() - 1,
                    "Packet snapshots must be isolated from caller map mutations");
            helper.assertTrue(encoded != EntityAnimationsSyncPacket.encodedPayload(replacement),
                    "Reloaded definitions must replace the cached payload");
            EntityAnimationsSyncPacket.clearEncodedCache();
            byte[] rebuilt = EntityAnimationsSyncPacket.encodedPayload(packet);
            helper.assertTrue(encoded != rebuilt && Arrays.equals(encoded, rebuilt),
                    "Shutdown cleanup must discard cached bytes while preserving future encoding");
            MinecraftRedux.LOGGER.info("Animation sync: 32 recipients reuse one {}-byte encoded snapshot", encoded.length);
        } finally {
            EntityAnimationsSyncPacket.clearEncodedCache();
        }
        helper.succeed();
    }
}
