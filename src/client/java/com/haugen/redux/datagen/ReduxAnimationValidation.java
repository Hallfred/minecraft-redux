package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.client.entity.animation.animator.KeyframeAnimator;
import com.haugen.redux.client.entity.model.animation.ModelPartModelAnimator;
import com.haugen.redux.entity.animation.AnimationChannel;
import com.haugen.redux.entity.animation.AnimationDefinition;
import com.haugen.redux.entity.animation.animator.Keyframe;
import com.haugen.redux.entity.animation.animator.ModelPartAnimationType;
import com.haugen.redux.entity.animation.animator.context.AnimationContextTracker;
import com.haugen.redux.entity.animation.animator.context.ModelPartAnimationContext;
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
            verifyModelInterpolation();
            MinecraftRedux.LOGGER.info("Validated cached client animation bindings, missing bones, interpolation and reload cleanup");
        } finally {
            AnimationLoader.CLIENT.apply(original);
            KeyframeAnimator.clearBindings();
        }
    }

    private static void verifyModelInterpolation() {
        var part = new ModelPart(List.of(), Map.of());
        var tracker = new AnimationContextTracker();
        ModelPartAnimationContext expected = null;
        ModelPartAnimationContext retained = null;
        Vector3f retainedTarget = null, retainedCurrent = null;
        for (int frame = 0; frame < 1000; frame++) {
            float target = (frame / 7) % 9 - 4;
            float progress = (frame % 5) * 0.1F;
            var targetVector = new Vector3f(target, 2, -target);
            if (expected == null || !expected.getTargetVector().equals(targetVector)) {
                expected = ModelPartAnimationContext.createWithProgress(progress, targetVector,
                        expected == null ? new Vector3f() : expected.getCurrentVector());
            }
            expected.setProgress(progress);
            expected.recalculateCurrentVector();
            ModelPartModelAnimator.animateModelPartPositionWithProgress(tracker, part, target, 2, -target, progress);
            var context = tracker.get(part, ModelPartAnimationType.POSITION);
            if (retained == null) {
                retained = context;
                retainedTarget = context.getTargetVector();
                retainedCurrent = context.getCurrentVector();
            }
            require(context == retained && context.getTargetVector() == retainedTarget
                    && context.getCurrentVector() == retainedCurrent, "Retargeting must reuse context and both vectors");
            require(expected.getCurrentVector().equals(part.x, part.y, part.z), "Retargeting must preserve progress interpolation");
        }

        expected = null;
        for (int frame = 0; frame < 1000; frame++) {
            float target = (frame / 13) % 11 - 5;
            var targetVector = new Vector3f(1, target, -target);
            if (expected == null || !expected.getCurrentVector().equals(targetVector)) {
                if (expected == null || !expected.getTargetVector().equals(targetVector)) {
                    expected = ModelPartAnimationContext.createWithTicks(frame, 5, targetVector,
                            expected == null ? new Vector3f() : expected.getCurrentVector());
                }
                expected.setCurrentTick(frame);
                expected.recalculateProgress();
                expected.recalculateCurrentVector();
            }
            ModelPartModelAnimator.animateModelPartRotationBasedOnTicks(tracker, part, frame, 1, target, -target, 5);
            require(expected.getCurrentVector().equals(part.xRot, part.yRot, part.zRot), "Retargeting must preserve tick interpolation");
        }
        var otherPart = new ModelPart(List.of(), Map.of());
        ModelPartModelAnimator.animateModelPartPositionWithProgress(tracker, otherPart, 100, 0, 0, 1);
        require(tracker.get(part, ModelPartAnimationType.POSITION) == retained && otherPart.x == 100,
                "Model parts and animation types must retain independent contexts");
        MinecraftRedux.LOGGER.info("Validated 2,000 model interpolation frames against replacement-context behaviour");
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
