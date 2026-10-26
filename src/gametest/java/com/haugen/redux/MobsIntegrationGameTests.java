package com.haugen.redux;

import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.CopperGolemEntity;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.registry.FriendsAndFoesBlocks;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.worldgen.fabric.processor.IceologerCabinArmorStandProcessor;
import com.haugen.redux.worldgen.fabric.processor.IllusionerShackItemFrameProcessor;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class MobsIntegrationGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void reduxInitializesMobsInReduxNamespace(GameTestHelper helper) {
        helper.assertTrue(!FabricLoader.getInstance().isModLoaded("friendsandfoes"),
                "Redux must initialize the integrated content without a separate Friends & Foes mod");
        for (String name : List.of("barnacle", "penguin", "copper_golem", "crab", "glare", "iceologer",
                "illusioner", "ice_chunk", "mauler", "moobloom", "rascal", "tuff_golem", "wildfire", "player_illusion")) {
            var id = FriendsAndFoes.makeID(name);
            helper.assertTrue(id.getNamespace().equals(MinecraftRedux.MOD_ID), "Integrated mob must use the Redux namespace");
            helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(id), "Missing integrated entity: " + id);
            var type = BuiltInRegistries.ENTITY_TYPE.get(id);
            var entity = type.create(helper.getLevel());
            helper.assertTrue(entity != null, "Cannot create integrated entity: " + id);
            if (entity instanceof Mob mob) {
                mob.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(mob.blockPosition()),
                        MobSpawnType.COMMAND, null);
            }
            if (entity instanceof LivingEntity mob) {
                helper.assertTrue(mob.getMaxHealth() > 0, "Missing entity attributes: " + id);
            }
            var saved = new CompoundTag();
            assert entity != null;
            helper.assertTrue(entity.save(saved), "Cannot save integrated entity: " + id);
            helper.assertTrue(saved.getString("id").equals(id.toString()), "Saved entity ID changed: " + id);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void removedLightningRodsAndCreativeTabAreNotRegistered(GameTestHelper helper) {
        for (String namespace : List.of("friendsandfoes", MinecraftRedux.MOD_ID)) {
            for (String name : List.of("exposed_lightning_rod", "weathered_lightning_rod", "oxidized_lightning_rod",
                    "waxed_lightning_rod", "waxed_exposed_lightning_rod", "waxed_weathered_lightning_rod",
                    "waxed_oxidized_lightning_rod")) {
                var id = ResourceLocation.fromNamespaceAndPath(namespace, name);
                helper.assertTrue(!BuiltInRegistries.BLOCK.containsKey(id), "Removed rod block remains registered: " + id);
                helper.assertTrue(!BuiltInRegistries.ITEM.containsKey(id), "Removed rod item remains registered: " + id);
                helper.assertTrue(!BuiltInRegistries.POINT_OF_INTEREST_TYPE.containsKey(id), "Removed rod POI remains registered: " + id);
            }
            helper.assertTrue(!BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(
                    ResourceLocation.fromNamespaceAndPath(namespace, "main_tab")), "Custom mob tab remains registered");
        }
        helper.assertTrue(!(Blocks.LIGHTNING_ROD instanceof WeatheringCopper), "Vanilla lightning rods must not oxidize");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vanillaRodBuildsWaxedCopperGolem(GameTestHelper helper) {
        var base = new BlockPos(2, 1, 2);
        helper.setBlock(base, Blocks.WAXED_EXPOSED_COPPER);
        helper.setBlock(base.above(), Blocks.CARVED_PUMPKIN);
        helper.setBlock(base.above(2), Blocks.LIGHTNING_ROD.defaultBlockState()
                .setValue(LightningRodBlock.FACING, Direction.UP));
        var golems = helper.getLevel().getEntitiesOfClass(CopperGolemEntity.class,
                new AABB(helper.absolutePos(base)).inflate(2));
        helper.assertTrue(golems.size() == 1, "A vanilla lightning rod must complete the copper golem pattern");
        helper.assertTrue(golems.getFirst().isWaxed(), "The golem must inherit wax from its copper body");
        helper.assertTrue(golems.getFirst().getOxidationLevel() == WeatheringCopper.WeatherState.EXPOSED,
                "The golem must inherit oxidation from its copper body");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mergedTagsRetainBothContentSets(GameTestHelper helper) {
        helper.assertTrue(ReduxBlocks.PALM_LEAVES.defaultBlockState().is(BlockTags.MINEABLE_WITH_HOE),
                "Palm leaves must remain mineable with a hoe");
        helper.assertTrue(FriendsAndFoesBlocks.BUTTERCUP.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_HOE),
                "Buttercups must remain mineable with a hoe after merging the datapacks");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void reduxLoadsMobAnimationsAndStructureProcessors(GameTestHelper helper) {
        helper.assertTrue(AnimationLoader.INSTANCE.getAnimation(FriendsAndFoes.makeID("copper_golem/idle")) != null,
                "Redux must register the mob animation reload listener and include its data");
        for (String name : List.of("iceologer_cabin_armor_stand_processor", "illusioner_shack_item_frame_processor")) {
            helper.assertTrue(BuiltInRegistries.STRUCTURE_PROCESSOR.containsKey(FriendsAndFoes.makeID(name)),
                    "Relocated platform services must register the structure processor: " + name);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void platformStructureProcessorListsDecodeAndRoundTrip(GameTestHelper helper) throws java.io.IOException {
        var ops = RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess());
        var resources = helper.getLevel().getServer().getResourceManager();
        var expected = java.util.Map.<String, Class<?>>of(
                "iceologer_cabin", IceologerCabinArmorStandProcessor.class,
                "illusioner_shack", IllusionerShackItemFrameProcessor.class);
        for (var entry : expected.entrySet()) {
            var resource = FriendsAndFoes.makeID("worldgen/processor_list/" + entry.getKey() + ".json");
            try (var reader = resources.getResourceOrThrow(resource).openAsReader()) {
                var json = JsonParser.parseReader(reader);
                var decoded = StructureProcessorType.DIRECT_CODEC.parse(ops, json).getOrThrow();
                var processor = decoded.list().stream().filter(entry.getValue()::isInstance).findFirst();
                helper.assertTrue(processor.isPresent(), "Processor list lost its platform processor: " + resource);
                var encoded = StructureProcessorType.SINGLE_CODEC.encodeStart(ops, processor.orElseThrow()).getOrThrow();
                var type = encoded.getAsJsonObject().get("processor_type").getAsString();
                String expectedType = entry.getKey().equals("iceologer_cabin")
                        ? "iceologer_cabin_armor_stand_processor" : "illusioner_shack_item_frame_processor";
                helper.assertTrue(type.equals(FriendsAndFoes.makeStringID(expectedType)),
                        "Platform processor must round-trip with its registered ID: " + type);
            }
        }
        helper.succeed();
    }
}
