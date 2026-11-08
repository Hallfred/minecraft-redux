package com.haugen.redux;

import com.google.gson.JsonParser;
import com.haugen.redux.entity.animation.*;
import com.haugen.redux.entity.animation.animator.Keyframe;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.worldgen.*;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.WeatheringCopper;
import org.joml.Vector3f;

public class ArchitectureGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void animationTransitionsSupportTickZeroAndInterruption(GameTestHelper helper) {
        var playback = new AnimationController();
        var idle = CrabAnimations.IDLE;
        var wave = CrabAnimations.WAVE;
        playback.register(idle);
        playback.register(wave);
        var channel = List.of(idle, wave);
        helper.assertTrue(playback.select(channel, idle, 0) && playback.context(idle).isRunning(),
                "A real animation starting at tick zero must be running");
        helper.assertTrue(!playback.select(channel, idle, 1), "Selecting the active animation must preserve its start");
        helper.assertTrue(playback.select(channel, wave, 2) && !playback.context(idle).isRunning()
                && playback.context(wave).isRunning(), "Interruption must replace the exclusive channel atomically");
        playback.context(wave).setCurrentTick(5);
        helper.assertTrue(!playback.context(wave).isAtLastKeyframe(5), "An animation must not finish early");
        playback.context(wave).setCurrentTick(6);
        helper.assertTrue(playback.context(wave).isAtLastKeyframe(5), "The final frame must have an explicit boundary");
        playback.stopAll();
        helper.assertTrue(!playback.context(wave).isRunning(), "Stop-all must stop the running channel");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void copperGolemFreezesAndResumesItsPoseTimeline(GameTestHelper helper) {
        var golem = ReduxEntities.COPPER_GOLEM.get().create(helper.getLevel());
        golem.tickCount = 0;
        golem.setEntityPose(com.haugen.redux.entity.pose.ReduxEntityPose.SPIN_HEAD);
        golem.setOxidationLevel(WeatheringCopper.WeatherState.OXIDIZED);
        golem.setCurrentAnimationTick(8);
        golem.updateKeyframeAnimations();
        helper.assertTrue(golem.getCurrentAnimationTick() == 8, "A statue must retain its saved timeline");
        golem.setOxidationLevel(WeatheringCopper.WeatherState.UNAFFECTED);
        golem.updateKeyframeAnimations();
        helper.assertTrue(golem.getCurrentAnimationTick() == 7, "An active golem must resume the same timeline");
        golem.stopRunningAnimations();
        helper.assertTrue(golem.getCurrentAnimationTick() == 0
                && !golem.isKeyframeAnimationRunning(CopperGolemAnimations.SPIN_HEAD), "Stop-all must reset gameplay and playback state");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void publishedAnimationChannelsOwnTheirInputs(GameTestHelper helper) {
        var vector = new Vector3f(1, 2, 3);
        var frame = new Keyframe(0, vector, AnimationChannel.Interpolations.LINEAR);
        var frames = new Keyframe[]{frame};
        var channel = new AnimationChannel(AnimationChannel.Target.POSITION, frames);
        vector.set(9);
        frames[0] = null;
        channel.keyframes()[0] = null;
        ((Vector3f) frame.preTarget()).set(20);
        helper.assertTrue(channel.keyframes()[0] == frame && frame.preX() == 1 && frame.postZ() == 3,
                "External arrays and vectors must not mutate a published snapshot");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void landscapeStagesRejectConflictingFlagsAndKeepLegacyData(GameTestHelper helper) {
        var codec = ThemedLandscapeFeature.Config.CODEC;
        helper.assertTrue(codec.parse(com.mojang.serialization.JsonOps.INSTANCE, JsonParser.parseString(
                "{\"theme\":\"marsh\",\"terrain\":true,\"pools\":true}")).error().isPresent(),
                "Conflicting legacy stages must be rejected");
        var old = codec.parse(com.mojang.serialization.JsonOps.INSTANCE, JsonParser.parseString(
                "{\"theme\":\"marsh\",\"pools\":true}")).getOrThrow();
        helper.assertTrue(old.stage() == ThemedLandscapeFeature.Stage.POOLS, "Saved legacy feature configs must still decode");
        var encoded = codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, old).getOrThrow().getAsJsonObject();
        helper.assertTrue(encoded.get("stage").getAsString().equals("pools") && !encoded.has("terrain") && !encoded.has("pools"),
                "New configs must serialize a single stage");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void structureProfilesUseNamespacedIdentity(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        var castle = registry.get(MinecraftRedux.id("end_castle"));
        helper.assertTrue(StructureTerrain.site(MinecraftRedux.id("end_castle"), castle) == StructureTerrain.Site.FLOATING,
                "The imported castle must retain its floating profile");
        helper.assertTrue(StructureTerrain.site(ResourceLocation.parse("anothermod:end_castle"), castle) == StructureTerrain.Site.LAND,
                "Another namespace must not inherit an imported structure's profile by filename");
        helper.assertTrue(StructurePieceRoles.template(MinecraftRedux.id("village/plains/houses/large_house_1"))
                == StructurePieceRoles.Role.BUILDING, "Uploaded buildings must have explicit roles");
        helper.assertTrue(StructurePieceRoles.template(ResourceLocation.parse("anothermod:village/plains/houses/test"))
                == StructurePieceRoles.Role.OTHER, "Template classification must respect namespace ownership");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void searchObserversCannotCompleteTheOperation(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        var target = registry.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE,
                ResourceLocation.withDefaultNamespace("village_plains")));
        var search = StructureLocateSearch.start(helper.getLevel(), HolderSet.direct(target), BlockPos.ZERO, 1);
        try {
            var observer = search.result().toCompletableFuture();
            observer.complete(null);
            helper.assertTrue(search.outcome() == StructureLocateSearch.Outcome.RUNNING,
                    "Completing an observer must not release tickets or complete the search");
            boolean[] callbackOnServer = {false};
            search.result().whenComplete((found, failure) -> callbackOnServer[0] = helper.getLevel().getServer().isSameThread());
            search.cancel();
            helper.assertTrue(search.isCancelled() && callbackOnServer[0], "Cancellation must publish its result on the server thread");
        } finally { search.cancel(); }
        helper.succeed();
    }
}
