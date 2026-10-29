package com.haugen.redux.client;

import com.haugen.redux.client.entity.animation.animator.KeyframeAnimator;
import com.haugen.redux.entity.animation.AnimationChannel;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.animator.Keyframe;
import com.haugen.redux.entity.animation.animator.context.AnimationContextTracker;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/** Runs against real Minecraft model classes, without a window or graphics context. */
public final class ClientRegressionChecks {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        AnimationLoader.registerClientThread();
        var id = ResourceLocation.parse("minecraft-redux:regression/idle");
        var holder = AnimationLoader.INSTANCE.getAnimationHolder(id);
        var tracker = new AnimationContextTracker();
        tracker.add(holder);
        var contextBeforeSync = tracker.get(holder);
        var server = new AnimationDefinition("idle", 1, false, Map.of());
        var client = new AnimationDefinition("idle", 2, false, Map.of());
        AnimationLoader.INSTANCE.apply(Map.of(id, server));
        AnimationLoader.CLIENT.apply(Map.of(id, client));
        require(holder.get().lengthInSeconds() == 2, "Client holders must read the client snapshot");
        require(tracker.get(holder) == contextBeforeSync, "Sync must preserve animation contexts created before definitions arrived");
        AnimationLoader.CLIENT.clear();
        require(!holder.isBound(), "Disconnect must clear client animations");
        require(tracker.get(holder) == contextBeforeSync, "A missing animation must not change its context key");
        require(AnimationLoader.INSTANCE.getAnimation(id).lengthInSeconds() == 1, "Disconnect must preserve server animations");
        AnimationLoader.CLIENT.apply(Map.of(id, server));
        require(holder.isBound(), "Existing holders must resolve the next connection's animations");

        var head = new ModelPart(List.of(), Map.of());
        var root = new ModelPart(List.of(), Map.of("head", head));
        HierarchicalModel<LivingEntity> model = new HierarchicalModel<>() {
            @Override public ModelPart root() { return root; }
            @Override public void setupAnim(LivingEntity entity, float a, float b, float c, float d, float e) {}
        };
        var malformed = new AnimationDefinition("empty", 0, true,
                Map.of("head", List.of(new AnimationChannel(AnimationChannel.Target.ROTATION, new Keyframe[0]))));
        KeyframeAnimator.animateKeyframe(model, malformed, 1000, 1, new Vector3f(), 1);
        require(Float.isFinite(head.xRot), "Empty channels and zero loop duration must not crash or produce NaN");
        var frame = new Keyframe(0, new Vector3f(1, 2, 3), new Vector3f(1, 2, 3), AnimationChannel.Interpolations.LINEAR);
        var valid = new AnimationDefinition("valid", 1, true,
                Map.of("head", List.of(new AnimationChannel(AnimationChannel.Target.ROTATION, frame))));
        KeyframeAnimator.animateKeyframe(model, valid, 500, 1, new Vector3f(), 1);
        require(head.xRot == 1 && head.yRot == 2 && head.zRot == 3, "Cached bone binding must animate the correct part");
        KeyframeAnimator.clearBindings();
        head.xRot = head.yRot = head.zRot = 0;
        KeyframeAnimator.animateKeyframe(model, valid, 500, 1, new Vector3f(), 1);
        require(head.xRot == 1, "Bindings must rebuild after clearing");
        KeyframeAnimator.animateKeyframe(model, valid, 500, 1, new Vector3f(), Float.NaN);
        require(Float.isFinite(head.xRot), "Invalid playback speed must be ignored");
        System.out.println("Client rendering and lifecycle regression checks passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
