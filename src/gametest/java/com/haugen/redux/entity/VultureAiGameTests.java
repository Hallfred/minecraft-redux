package com.haugen.redux.entity;

import com.haugen.redux.registry.ReduxEntities;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public class VultureAiGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void foodGoalInvalidatesCachedTargetsAndThrottlesRescans(GameTestHelper helper) {
        var level = helper.getLevel();
        var vulture = helper.spawn(ReduxEntities.VULTURE, new BlockPos(2, 3, 2));
        vulture.setNoAi(true);
        vulture.setNoGravity(true);
        var at = vulture.position().add(8, 0, 0);
        var first = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.ROTTEN_FLESH));
        first.setNoGravity(true);
        level.addFreshEntity(first);
        var goal = new Vulture.VultureSearchForFoodGoal(vulture, 1.2, Ingredient.of(Items.ROTTEN_FLESH), 12, 24);
        helper.assertTrue(goal.canUse(), "Food in range must start pursuit");
        goal.start();
        helper.assertTrue(goal.canContinueToUse(), "A valid cached item must remain a pursuit target");

        var replacement = new ItemEntity(level, at.x, at.y, at.z + 1, new ItemStack(Items.ROTTEN_FLESH));
        replacement.setNoGravity(true);
        level.addFreshEntity(replacement);
        first.discard();
        helper.assertTrue(!goal.canContinueToUse(), "A removed target must end pursuit even if other food is nearby");
        goal.stop();
        helper.assertTrue(!goal.canUse(), "Losing a target must not trigger another scan in the same tick");
        helper.runAfterDelay(21, () -> {
            helper.assertTrue(goal.canUse(), "Food must be discoverable again after the search interval");
            goal.start();
            replacement.setItem(new ItemStack(Items.STONE));
            helper.assertTrue(!goal.canContinueToUse(), "A cached item that ceases to be food must be rejected");
            goal.stop();
            helper.succeed();
        });
    }
}
