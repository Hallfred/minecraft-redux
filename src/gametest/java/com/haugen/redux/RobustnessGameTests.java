package com.haugen.redux;

import com.google.gson.JsonParser;
import com.haugen.redux.content.spear.SpearCombat;
import com.haugen.redux.content.spear.SpearContent;
import com.haugen.redux.entity.ai.brain.task.RandomBlockSearchTask;
import com.haugen.redux.entity.ai.brain.task.crab.CrabLocateBurrowSpotTask;
import com.haugen.redux.entity.ai.brain.task.penguin.PenguinLocateEggSpotTask;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationParser;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.registry.ReduxMemoryModuleTypes;
import com.haugen.redux.worldgen.feature.LeveledRandomPatchConfig;
import com.haugen.redux.worldgen.processor.CitadelBottomProcessor;
import com.haugen.redux.worldgen.processor.StructureEntityProcessor;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

public class RobustnessGameTests implements FabricGameTest {
    private static String animation(String length, String frames) {
        return "{\"length\":" + length + ",\"loop\":true,\"animations\":[{\"bone\":\"head\",\"target\":\"rotation\",\"keyframes\":" + frames + "}]}";
    }

    private static String frame(String time) {
        return "{\"timestamp\":" + time + ",\"target\":[0,0,0],\"interpolation\":\"linear\"}";
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void animationCodecRejectsMalformedChannels(GameTestHelper helper) {
        for (String json : new String[]{animation("1", "[]"), animation("0", "[" + frame("0") + "]"),
                animation("-1", "[" + frame("0") + "]"), animation("1e50", "[" + frame("0") + "]"),
                animation("1", "[" + frame("0.8") + "," + frame("0.2") + "]"),
                animation("1", "[" + frame("0") + "," + frame("0") + "]"),
                animation("1", "[" + frame("-0.1") + "]"),
                animation("1", "[" + frame("0").replace("[0,0,0]", "[1e50,0,0]") + "]")}) {
            helper.assertTrue(AnimationParser.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).error().isPresent(),
                    "Malformed animation must be rejected: " + json);
        }
        helper.assertTrue(AnimationParser.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(animation("1", "[" + frame("0") + "," + frame("1") + "]"))).result().isPresent(),
                "Valid channels must remain supported");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void invalidOxidationFallsBackWithoutBreakingValidSaves(GameTestHelper helper) {
        var golem = ReduxEntities.COPPER_GOLEM.get().create(helper.getLevel());
        for (int value : new int[]{-1, 4, Integer.MIN_VALUE, Integer.MAX_VALUE, 1, 2}) {
            var tag = new CompoundTag();
            golem.addAdditionalSaveData(tag);
            tag.putInt("OxidationLevel", value);
            golem.readAdditionalSaveData(tag);
            helper.assertTrue(golem.getOxidationLevel() == (value == 1 ? WeatheringCopper.WeatherState.EXPOSED
                    : value == 2 ? WeatheringCopper.WeatherState.WEATHERED : WeatheringCopper.WeatherState.UNAFFECTED),
                    "Invalid oxidation must fall back; valid values must survive");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void patchCodecRejectsExcessiveWork(GameTestHelper helper) {
        var ops = RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess());
        String base = "{\"tries\":128,\"xz_spread\":7,\"y_spread\":3,\"feature\":{\"feature\":{\"type\":\"minecraft:no_op\",\"config\":{}},\"placement\":[]}}";
        helper.assertTrue(LeveledRandomPatchConfig.CODEC.parse(ops, JsonParser.parseString(base)).result().isPresent(), "Valid patches must decode");
        for (String invalid : new String[]{base.replace("128", "2147483647"), base.replace("7,", "2147483647,"),
                base.replace("3,", "2147483647,"), base.replace("128", "-1")}) {
            helper.assertTrue(LeveledRandomPatchConfig.CODEC.parse(ops, JsonParser.parseString(invalid)).error().isPresent(),
                    "Patch workloads must be bounded");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void randomBlockSearchSpreadsWorkAndFindsTargets(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
        pig.setNoAi(true);
        final int[] examined = {0};
        final BlockPos[] result = {null};
        var task = new RandomBlockSearchTask<Pig>(Map.of(), 16, 8) {
            @Override protected boolean isCandidate(ServerLevel level, Pig mob, BlockPos pos) {
                examined[0]++;
                return pos.equals(mob.blockPosition());
            }
            @Override protected void onResult(ServerLevel level, Pig mob, BlockPos pos) { result[0] = pos; }
        };
        helper.assertTrue(task.tryStart(helper.getLevel(), pig, 0), "Search must start");
        task.tickOrStop(helper.getLevel(), pig, 1);
        helper.assertTrue(examined[0] <= 256 && result[0] == null, "Search must respect its per-tick budget");
        for (int tick = 2; tick <= 80; tick++) task.tickOrStop(helper.getLevel(), pig, tick);
        helper.assertTrue(pig.blockPosition().equals(result[0]), "Multi-tick search must retain its matching target");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sphericalSearchFinishesWithoutTruncatingItsCoverage(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
        pig.setNoAi(true);
        BlockPos origin = pig.blockPosition().immutable();
        int[] examined = {0};
        BlockPos[] result = {null};
        var task = new RandomBlockSearchTask<Pig>(Map.of(), 16) {
            @Override protected boolean isCandidate(ServerLevel level, Pig mob, BlockPos pos) {
                helper.assertTrue(origin.closerThan(pos, 16), "Search must retain the original strict-radius sphere");
                examined[0]++;
                return pos.equals(origin);
            }
            @Override protected void onResult(ServerLevel level, Pig mob, BlockPos pos) { result[0] = pos; }
        };
        helper.assertTrue(task.tryStart(helper.getLevel(), pig, 0), "Spherical search must start");
        for (int tick = 1; tick <= 100; tick++) {
            int previous = examined[0];
            task.tickOrStop(helper.getLevel(), pig, tick);
            helper.assertTrue(examined[0] - previous <= 256, "Each search tick must stay bounded");
        }
        helper.assertTrue(result[0] == null, "Full spherical coverage needs more than the old 100-tick timeout");
        for (int tick = 101; tick <= 125; tick++) task.tickOrStop(helper.getLevel(), pig, tick);
        helper.assertTrue(origin.equals(result[0]), "Search must finish and publish its matching target");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void interruptedEggSearchesRetainTheirEggs(GameTestHelper helper) {
        var level = helper.getLevel();
        var crab = helper.spawn(ReduxEntities.CRAB.get(), new BlockPos(2, 2, 2));
        crab.setNoAi(true);
        crab.setHome(crab.getNewHome());
        crab.setHasEgg(true);
        crab.getBrain().setMemory(ReduxMemoryModuleTypes.CRAB_HAS_EGG.get(), true);
        var crabSearch = new CrabLocateBurrowSpotTask();
        helper.assertTrue(crabSearch.tryStart(level, crab, 0), "Crab search must start near its home");
        crabSearch.tickOrStop(level, crab, 1);
        crabSearch.doStop(level, crab, 2);
        helper.assertTrue(crab.hasEgg() && crab.getBurrowSpotPos() == null,
                "Changing activities during a search must preserve the crab's egg");

        var penguin = helper.spawn(ReduxEntities.PENGUIN.get(), new BlockPos(3, 2, 2));
        penguin.setNoAi(true);
        penguin.setHasEgg(true);
        penguin.getBrain().setMemory(ReduxMemoryModuleTypes.PENGUIN_HAS_EGG.get(), true);
        var penguinSearch = new PenguinLocateEggSpotTask();
        helper.assertTrue(penguinSearch.tryStart(level, penguin, 0), "Penguin search must start");
        penguin.setPos(penguin.position().add(5, 0, 0));
        penguinSearch.tickOrStop(level, penguin, 1);
        helper.assertTrue(penguin.hasEgg() && penguin.getEggSpotPos() == null,
                "Moving away must cancel the search without discarding the penguin's egg");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void citadelProcessorHonorsDirectionAndLength(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 3, 2));
        for (int dx = 1; dx <= 4; dx++) level.setBlock(origin.east(dx), Blocks.AIR.defaultBlockState(), 2);
        var processor = CitadelBottomProcessor.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString("""
                {"target_block":{"Name":"minecraft:yellow_concrete"},"target_block_output":{"Name":"minecraft:nether_bricks"},
                 "direction":"east","pillar_length":2}
                """)).getOrThrow();
        var info = new StructureTemplate.StructureBlockInfo(origin, Blocks.YELLOW_CONCRETE.defaultBlockState(), null);
        processor.processBlock(level, origin, origin, info, info, new StructurePlaceSettings());
        helper.assertTrue(level.getBlockState(origin.east()).is(Blocks.NETHER_BRICKS)
                && level.getBlockState(origin.east(2)).is(Blocks.NETHER_BRICKS)
                && level.getBlockState(origin.east(3)).isAir(), "Pillar must stop at its configured length and direction");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void processedStructureReportsSuccessAndIsolatesPlacement(GameTestHelper helper) throws Exception {
        var template = new StructureTemplate();
        template.load(helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK), TagParser.parseTag("""
                {size:[1,1,1],palette:[{Name:"minecraft:stone"}],blocks:[{pos:[0,0,0],state:0}],
                 entities:[{pos:[0.5d,1.0d,0.5d],blockPos:[0,1,0],nbt:{id:"minecraft:armor_stand"}}]}
                """));
        int[] calls = {0};
        var processor = new StructureEntityProcessor() {
            @Override public StructureTemplate.StructureEntityInfo processEntity(ServerLevelAccessor world, BlockPos pos, BlockPos pivot,
                    StructureTemplate.StructureEntityInfo original, StructureTemplate.StructureEntityInfo transformed, StructurePlaceSettings settings) {
                calls[0]++;
                return null;
            }
            @Override protected StructureProcessorType<?> getType() { return StructureProcessorType.NOP; }
        };
        var at = helper.absolutePos(new BlockPos(2, 2, 2));
        helper.assertTrue(template.placeInWorld(helper.getLevel(), at, at, new StructurePlaceSettings().addProcessor(processor),
                helper.getLevel().random, 2), "Custom entity processing must report successful block placement");
        helper.assertTrue(template.placeInWorld(helper.getLevel(), at.east(2), at.east(2), new StructurePlaceSettings(),
                helper.getLevel().random, 2), "A later vanilla placement must remain independent");
        helper.assertTrue(calls[0] == 1, "Custom processor context must not escape its placement");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void spearJabEnforcesCooldownAndSpectatorRules(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2))));
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(SpearContent.IRON));
        for (int i = 0; i < 30; i++) player.tick();
        helper.assertTrue(SpearCombat.jab(player), "A charged spear can jab");
        helper.assertTrue(!SpearCombat.jab(player), "A second jab in the same tick must be rejected");
        var spectator = helper.makeMockPlayer(GameType.SPECTATOR);
        spectator.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(SpearContent.IRON));
        for (int i = 0; i < 30; i++) spectator.tick();
        helper.assertTrue(!SpearCombat.jab(spectator), "Spectators must not jab");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void crabDanceFollowsJukeboxPlayback(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.JUKEBOX);
        var jukebox = (JukeboxBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 2, 3)));
        jukebox.setTheItem(new ItemStack(Items.MUSIC_DISC_13));
        var crab = helper.spawn(ReduxEntities.CRAB.get(), new BlockPos(2, 2, 2));
        crab.setNoAi(true);
        crab.setNoGravity(true);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(crab.isDancing(), "Crab must discover a playing jukebox from loaded block entities");
            jukebox.setTheItem(ItemStack.EMPTY);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(!crab.isDancing(), "Stopping playback must invalidate the cached jukebox");
                helper.succeed();
            });
        });
    }
}
