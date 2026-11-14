package com.haugen.redux.network.packet;

import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationParser;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.HashMap;
import java.util.List;

public class AnimationSyncGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void animationPacketsRoundTripAndDoNotSendStaleReloadedData(GameTestHelper helper) {
        var definitions = AnimationLoader.INSTANCE.getAnimations();
        helper.assertTrue(!definitions.isEmpty(), "Animation fixtures must be loaded");
        var original = new EntityAnimationsSyncPacket(definitions);
        var changed = new HashMap<>(definitions);
        changed.remove(changed.keySet().iterator().next());
        var expectedChanged = java.util.Map.copyOf(changed);
        var replacement = new EntityAnimationsSyncPacket(changed);
        changed.clear();
        // Alternate snapshots through the real wire encoder/decoder. Cache layout and
        // byte-array identity are irrelevant; recipients must receive the right data.
        for (var packet : List.of(original, replacement, original)) {
            var expectedDefinitions = packet == replacement ? expectedChanged : definitions;
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            try {
                EntityAnimationsSyncPacket.TYPE.encode(packet, buffer);
                var decoded = EntityAnimationsSyncPacket.TYPE.decode(buffer);
                helper.assertTrue(buffer.readableBytes() == 0 && decoded.entityAnimations().keySet().equals(expectedDefinitions.keySet()),
                        "Animation reload or caller mutation changed the transmitted snapshot");
                for (var entry : expectedDefinitions.entrySet()) {
                    var encoded = AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, entry.getValue()).getOrThrow();
                    // The parser normalizes degrees/radians and scales during decoding.
                    var normalized = AnimationParser.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
                    var expected = AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, normalized).getOrThrow();
                    var actual = AnimationParser.CODEC.encodeStart(NbtOps.INSTANCE, decoded.entityAnimations().get(entry.getKey())).getOrThrow();
                    helper.assertTrue(expected.equals(actual), "Animation data changed in transit: " + entry.getKey());
                }
            } finally { buffer.release(); }
        }
        helper.succeed();
    }
}
