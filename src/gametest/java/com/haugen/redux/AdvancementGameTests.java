package com.haugen.redux;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public class AdvancementGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void viewportCanReachEveryEdgeAcrossNegativeCoordinates(GameTestHelper helper) {
        // The Redux tree extends both left and above its root at (0, 0).
        var pan = (java.util.function.DoubleBinaryOperator) (offset, delta) ->
                com.haugen.redux.advancement.AdvancementViewport.pan(offset, delta, -448, 252, 234);
        helper.assertTrue(pan.applyAsDouble(100, 10) == 110, "Dragging must preserve positive offsets without snapping to zero");
        helper.assertTrue(pan.applyAsDouble(100, 10000) == 448, "Leftmost negative nodes must be reachable");
        helper.assertTrue(pan.applyAsDouble(100, -10000) == -18, "Rightmost nodes must be reachable");
        helper.assertTrue(com.haugen.redux.advancement.AdvancementViewport.pan(0, 10000, -162, 837, 113) == 162, "Topmost negative nodes must be reachable");
        helper.assertTrue(com.haugen.redux.advancement.AdvancementViewport.pan(0, -10000, -162, 837, 113) == -724, "Bottommost nodes must be reachable");
        helper.assertTrue(com.haugen.redux.advancement.AdvancementViewport.pan(0, 10000, -56, 28, 234) == 131, "Small trees stay centered on an axis that fits");
        helper.assertTrue(com.haugen.redux.advancement.AdvancementViewport.pan(0, -10000, 0, 700, 234) == -466, "Positive-only layouts retain valid bounds");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void singleTreeLoadsWithGoalsAndHiddenChallenges(GameTestHelper helper) {
        var manager = helper.getLevel().getServer().getAdvancements();
        var redux = manager.getAllAdvancements().stream().filter(a -> a.id().getNamespace().equals(MinecraftRedux.MOD_ID)
                && a.id().getPath().startsWith("redux/")).toList();
        helper.assertTrue(redux.size() == 66, "All 65 named advancements and the root must decode successfully; loaded " + redux.size());
        helper.assertTrue(redux.stream().filter(a -> a.value().parent().isEmpty()).count() == 1, "Exactly one Redux root");
        helper.assertTrue(manager.getAllAdvancements().stream().noneMatch(a -> a.id().getNamespace().equals("minecraft")
                && a.value().display().isPresent()), "Vanilla advancement tabs must be replaced");
        helper.assertTrue(manager.getAllAdvancements().stream().anyMatch(a -> a.id().getPath().startsWith("recipes/")), "Recipe unlocks must survive");
        var challenge = manager.get(MinecraftRedux.id("redux/on_a_rail")).value().display().orElseThrow();
        helper.assertTrue(challenge.isHidden() && challenge.getType() == net.minecraft.advancements.AdvancementType.CHALLENGE, "Starred entries are hidden challenges");
        var diamond = manager.get(MinecraftRedux.id("redux/diamonds")).value().display().orElseThrow();
        helper.assertTrue(diamond.getType() == net.minecraft.advancements.AdvancementType.GOAL, "Diamond milestone uses goal frame");
        helper.assertTrue(diamond.getX() < 0 && diamond.getY() > 0, "Mining belongs lower left");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void explorationIncludesVanillaAndEveryLoadedModBiome(GameTestHelper helper) {
        var advancement = helper.getLevel().getServer().getAdvancements().get(MinecraftRedux.id("redux/adventuring_time")).value();
        var expected = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .keySet().stream().filter(id -> !id.equals(net.minecraft.world.level.biome.Biomes.THE_VOID.location()))
                .filter(id -> !com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy.INSTANCE.biomes().containsKey(id))
                .map(Object::toString).collect(java.util.stream.Collectors.toSet());
        helper.assertTrue(advancement.criteria().keySet().equals(expected), "Exploration must include every available registered biome");
        helper.assertTrue(expected.contains("minecraft:plains") && expected.contains("minecraft:nether_wastes")
                && expected.contains("minecraft:the_end") && expected.contains("minecraft-redux:wooded_marble_cliffs"), "All dimensions and distinct Redux variants must count");
        helper.assertTrue(advancement.requirements().size() == expected.size(), "Every biome must be required individually");
        // A foreign namespace simulates a biome contributed by another mod or datapack.
        var json = new com.google.gson.JsonObject();
        com.haugen.redux.advancement.ReduxBiomeAdvancement.expand(json, java.util.stream.Stream.of(
                net.minecraft.resources.ResourceLocation.parse("another-mod:rainforest"),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("plains")));
        helper.assertTrue(json.getAsJsonObject("criteria").has("another-mod:rainforest"), "Other mods must not be filtered out");
        helper.succeed();
    }

    private static boolean done(ServerPlayer player, String path) {
        var advancement = player.server.getAdvancements().get(MinecraftRedux.id("redux/" + path));
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
}
