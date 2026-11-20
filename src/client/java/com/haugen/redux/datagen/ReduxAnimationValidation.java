package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.client.entity.animation.animator.KeyframeAnimator;
import com.haugen.redux.client.entity.model.animation.KeyframeModelAnimator;
import com.haugen.redux.client.entity.model.animation.ModelPartModelAnimator;
import com.haugen.redux.entity.animation.AnimationChannel;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.animator.Keyframe;
import com.haugen.redux.entity.animation.animator.context.AnimationContextTracker;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Exercises client animation code during datagen without opening a game window. */
final class ReduxAnimationValidation {
    static void verify() {
        var original = AnimationLoader.CLIENT.getAnimations();
        try {
            KeyframeAnimator.clearBindings();
            var model = new TestModel();
            var animation = animation(2);
            var scratch = new Vector3f();
            for (int i = 0; i < 1000; i++) {
                model.head.x = 0;
                KeyframeAnimator.animateKeyframe(model, animation, 500, 1, scratch, 1);
                require(model.head.x == 1, "Bound animation must preserve interpolation");
            }
            require(model.lookups == 2, "Present and absent bones must each be resolved only once");
            var replacement = animation(4);
            model.head.x = 0;
            KeyframeAnimator.animateKeyframe(model, replacement, 500, 1, scratch, 1);
            require(model.head.x == 2, "Definitions with the same name must have independent bindings");

            // Replace the model tree to make stale bindings observable after a resource reload.
            ModelPart oldHead = model.head;
            model.head = new ModelPart(List.of(), Map.of());
            model.root = new ModelPart(List.of(), Map.of("head", model.head));
            AnimationLoader.CLIENT.apply(Map.of(MinecraftRedux.id("validation"), replacement));
            KeyframeAnimator.animateKeyframe(model, replacement, 500, 1, scratch, 1);
            require(model.head.x == 2 && oldHead.x == 2, "Reloads must discard old model part bindings");
            int lookups = model.lookups;
            KeyframeAnimator.clearBindings();
            model.head.x = 0;
            KeyframeAnimator.animateKeyframe(model, animation, 500, 1, scratch, 1);
            require(model.head.x == 1 && model.lookups == lookups + 2, "Explicit clearing must rebuild bindings");

            model.head.x = 0;
            KeyframeAnimator.animateKeyframe(model, animation, 500, 1, scratch, 2);
            require(model.head.x == 0.5F, "Speed scaling must preserve existing timing");
            KeyframeAnimator.animateKeyframe(model, animation, 500, 1, scratch, Float.NaN);
            require(model.head.x == 0.5F, "Invalid speeds must leave the model unchanged");
            verifyKeyframePlayback(model);
            verifyModelInterpolation();
            verifySingleAxisInterpolation();
            MinecraftRedux.LOGGER.info("Validated cached client animation bindings, missing bones, interpolation and reload cleanup");
        } finally {
            AnimationLoader.CLIENT.apply(original);
            KeyframeAnimator.clearBindings();
        }
    }

    private static void verifyKeyframePlayback(TestModel model) {
        var holder = AnimationLoader.CLIENT.getAnimationHolder(MinecraftRedux.id("validation"));
        var tracker = new AnimationContextTracker();
        tracker.add(holder);
        model.head.x = 0;
        KeyframeModelAnimator.updateKeyframeAnimations(model, tracker, List.of(holder), 10, 1);
        require(model.head.x == 0, "Stopped keyframes must leave the model unchanged");

        KeyframeModelAnimator.updateStaticKeyframeAnimation(model, tracker, holder, 0, 5, 1);
        require(model.head.x == 1, "Static keyframes must start at tick zero");
        model.head.x = 0;
        KeyframeModelAnimator.updateStaticKeyframeAnimation(model, tracker, holder, 5, 10, 1);
        require(model.head.x == 2, "Static keyframes must continue from their original start tick");
        model.head.x = 0;
        KeyframeModelAnimator.updateKeyframeAnimations(model, tracker, List.of(holder), 15, 1);
        require(model.head.x == 3, "Active keyframes must advance through regular playback");
    }

    private static void verifyModelInterpolation() {
        var part = new ModelPart(List.of(), Map.of());
        var tracker = new AnimationContextTracker();
        ModelPartModelAnimator.animateModelPartPositionWithProgress(tracker, part, 8, 4, -4, 0.25F);
        require(part.x == 2 && part.y == 1 && part.z == -1, "Progress must reach the requested fraction");
        ModelPartModelAnimator.animateModelPartPositionWithProgress(tracker, part, 8, 4, -4, 0.5F);
        require(part.x == 5 && part.y == 2.5F && part.z == -2.5F, "Repeated updates must interpolate from the current pose");
        ModelPartModelAnimator.animateModelPartPositionWithProgress(tracker, part, -3, 0, 2, 0.5F);
        require(part.x == 1 && part.y == 1.25F && part.z == -0.25F, "Retargeting must preserve the current pose");

        ModelPartModelAnimator.animateModelPartRotationBasedOnTicks(tracker, part, 0, 0, 10, 0, 4);
        ModelPartModelAnimator.animateModelPartRotationBasedOnTicks(tracker, part, 2, 0, 10, 0, 4);
        require(part.yRot == 5, "Rotation must reach the midpoint at half duration");
        ModelPartModelAnimator.animateModelPartRotationBasedOnTicks(tracker, part, 3, 0, -5, 0, 2);
        require(part.yRot == 5, "Changing a target must restart timing without snapping");
        ModelPartModelAnimator.animateModelPartRotationBasedOnTicks(tracker, part, 4, 0, -5, 0, 2);
        require(part.yRot == 0, "Retargeted rotation must use its new duration");
        ModelPartModelAnimator.animateModelPartRotationBasedOnTicks(tracker, part, 5, 0, -5, 0, 2);
        require(part.yRot == -5 && part.x == 1, "Rotation must finish without changing position");
        var otherPart = new ModelPart(List.of(), Map.of());
        ModelPartModelAnimator.animateModelPartPositionWithProgress(tracker, otherPart, 100, 0, 0, 1);
        require(otherPart.x == 100 && part.x == 1, "Model parts must animate independently");
    }

    private static void verifySingleAxisInterpolation() {
        var tracker = new AnimationContextTracker();
        var part = new ModelPart(List.of(), Map.of());
        part.setPos(1, 2, 3);
        ModelPartModelAnimator.animateZPositionBasedOnTicks(tracker, part, 0, 7, 4);
        ModelPartModelAnimator.animateZPositionBasedOnTicks(tracker, part, 2, 7, 4);
        require(part.x == 1 && part.y == 2 && part.z == 5, "Tick-based Z translation must preserve X and Y");

        part.setRotation(1, 2, 3);
        ModelPartModelAnimator.animateModelPartZRotationBasedOnTicks(tracker, part, 0, 7, 4);
        ModelPartModelAnimator.animateModelPartZRotationBasedOnTicks(tracker, part, 2, 7, 4);
        require(part.xRot == 1 && part.yRot == 2 && part.zRot == 5, "Tick-based Z rotation must preserve X and Y");

        ModelPartModelAnimator.animateZRotationBasedOnProgress(tracker, part, 9, 0.5F);
        require(part.xRot == 1 && part.yRot == 2 && part.zRot == 7, "Progress-based Z rotation must preserve X and Y");
    }

    private static AnimationDefinition animation(float target) {
        var channel = new AnimationChannel(AnimationChannel.Target.POSITION,
                new Keyframe(0, new Vector3f(), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1, new Vector3f(target, 0, 0), AnimationChannel.Interpolations.LINEAR));
        return new AnimationDefinition("validation", 1, true,
                Map.of("head", List.of(channel), "missing", List.of(channel)));
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalStateException(message);
    }

    private static final class TestModel extends HierarchicalModel<Entity> {
        ModelPart head = new ModelPart(List.of(), Map.of());
        ModelPart root = new ModelPart(List.of(), Map.of("head", head));
        int lookups;

        @Override public ModelPart root() { return root; }
        @Override public Optional<ModelPart> getAnyDescendantWithName(String name) {
            lookups++;
            return super.getAnyDescendantWithName(name);
        }
        @Override public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                        float netHeadYaw, float headPitch) {}
    }

    private ReduxAnimationValidation() {}
}
