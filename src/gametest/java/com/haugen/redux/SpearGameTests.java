package com.haugen.redux;

import com.haugen.redux.content.spear.SpearCombat;
import com.haugen.redux.content.spear.SpearContent;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class SpearGameTests implements FabricGameTest {
    private Player attacker(GameTestHelper helper, ItemStack spear) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, spear);
        player.setNoGravity(true);
        for (int tick = 0; tick < 50; tick++) player.tick();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 1));
        player.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    private Husk target(GameTestHelper helper, int z) {
        Husk target = helper.spawn(EntityType.HUSK, new BlockPos(2, 1, z));
        target.setNoAi(true);
        return target;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void jabPiercesAndRequiresCooldown(GameTestHelper helper) {
        ItemStack spear = new ItemStack(SpearContent.IRON);
        Player player = attacker(helper, spear);
        Husk near = target(helper, 4);
        Husk far = target(helper, 5);
        helper.assertTrue(SpearCombat.jab(player), "Charged spear must permit a jab");
        helper.assertTrue(near.getHealth() < near.getMaxHealth() && far.getHealth() < far.getMaxHealth(), "Jab must pierce both targets within reach");
        helper.assertTrue(spear.getDamageValue() == 2, "Each hit must consume durability");
        helper.assertTrue(!SpearCombat.jab(player), "Repeated requests must not bypass attack cooldown");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void jabRespectsWallsAndMinimumReach(GameTestHelper helper) {
        Player player = attacker(helper, new ItemStack(SpearContent.IRON));
        Husk tooClose = target(helper, 2);
        Husk behindWall = target(helper, 5);
        helper.setBlock(new BlockPos(2, 2, 3), Blocks.STONE);
        SpearCombat.jab(player);
        helper.assertTrue(tooClose.getHealth() == tooClose.getMaxHealth(), "Spear must not hit inside its minimum reach");
        helper.assertTrue(behindWall.getHealth() == behindWall.getMaxHealth(), "Spear must not hit through walls");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lungeScalesAndChecksHungerAndVehicle(GameTestHelper helper) {
        ItemStack spear = new ItemStack(SpearContent.DIAMOND);
        spear.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(SpearContent.LUNGE), 3);
        Player player = attacker(helper, spear);
        helper.assertTrue(SpearCombat.applyLunge(player, spear), "Lunge III must activate");
        helper.assertTrue(Math.abs(player.getDeltaMovement().z - 1.374) < 0.001 && player.getDeltaMovement().y == 0, "Lunge III must apply a horizontal level-scaled impulse");
        helper.assertTrue(spear.getDamageValue() == 1, "Lunge must consume additional durability even on a miss");
        helper.assertTrue(player.getFoodData().getExhaustionLevel() >= 12, "Lunge III must consume 12 exhaustion");
        player.getFoodData().setFoodLevel(6);
        player.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(!SpearCombat.applyLunge(player, spear), "Lunge requires at least seven hunger points");
        player.getFoodData().setFoodLevel(20);
        var mount = helper.spawn(EntityType.PIG, new BlockPos(2, 1, 1));
        player.startRiding(mount);
        helper.assertTrue(!SpearCombat.applyLunge(player, spear), "Lunge must not activate while mounted");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void chargeNeedsSpeedAndHasContactCooldown(GameTestHelper helper) {
        ItemStack spear = new ItemStack(SpearContent.IRON);
        Player player = attacker(helper, spear);
        Husk victim = target(helper, 4);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        int elapsed = (int) (SpearContent.IRON.settings().delaySeconds() * 20);
        // Align the recorded position before testing stationary contact.
        player.baseTick();
        player.baseTick();
        SpearCombat.clearContacts(player);
        SpearCombat.charge(player, spear, SpearContent.IRON, elapsed);
        helper.assertTrue(victim.getHealth() == victim.getMaxHealth(), "Stationary charging must not deal damage");
        SpearCombat.clearContacts(player);
        player.setDeltaMovement(0, 0, 0.6);
        SpearCombat.charge(player, spear, SpearContent.IRON, elapsed);
        helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "Moving into a target must deal kinetic damage");
        int damage = spear.getDamageValue();
        SpearCombat.charge(player, spear, SpearContent.IRON, elapsed);
        helper.assertTrue(spear.getDamageValue() == damage, "Sustained contact must not hit again immediately");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void chargeDismountsFastMovingTargets(GameTestHelper helper) {
        ItemStack spear = new ItemStack(SpearContent.DIAMOND);
        Player player = attacker(helper, spear);
        Husk rider = target(helper, 4);
        var mount = helper.spawn(EntityType.PIG, new BlockPos(2, 1, 4));
        rider.startRiding(mount);
        player.startUsingItem(InteractionHand.MAIN_HAND);
        player.setDeltaMovement(0, 0, .8);
        SpearCombat.charge(player, spear, SpearContent.DIAMOND, 10);
        helper.assertTrue(!rider.isPassenger(), "A fast charge must dismount a struck rider");
        helper.succeed();
    }
}
