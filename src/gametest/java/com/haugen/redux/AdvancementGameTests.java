package com.haugen.redux;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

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
    public void reduxTreeReplacesVanillaTabsWithoutRemovingRecipeUnlocks(GameTestHelper helper) {
        var manager = helper.getLevel().getServer().getAdvancements();
        var redux = manager.getAllAdvancements().stream().filter(a -> a.id().getNamespace().equals(MinecraftRedux.MOD_ID)
                && a.id().getPath().startsWith("redux/")).toList();
        helper.assertTrue(redux.stream().filter(a -> a.value().parent().isEmpty()).count() == 1, "Exactly one Redux root");
        helper.assertTrue(manager.getAllAdvancements().stream().noneMatch(a -> a.id().getNamespace().equals("minecraft")
                && a.value().display().isPresent()), "Vanilla advancement tabs must be replaced");
        helper.assertTrue(manager.getAllAdvancements().stream().anyMatch(a -> a.id().getPath().startsWith("recipes/")), "Recipe unlocks must survive");
        helper.succeed();
    }

}
