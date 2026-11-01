package com.haugen.redux;

import com.haugen.redux.entity.projectile.EnderBullet;
import com.haugen.redux.registry.ReduxEntities;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;

public class EndermanGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void summonCompletesAndRecruitsNearbyEndermen(GameTestHelper helper) {
        var caster = helper.spawn(ReduxEntities.END_ISLANDS_ENDERMAN, 1, 1, 1);
        var ally = helper.spawn(EntityType.ENDERMAN, 3, 1, 1);
        var target = helper.spawn(EntityType.COW, 5, 1, 1);
        caster.setNoAi(true);
        ally.setNoAi(true);
        target.setNoAi(true);
        caster.setTarget(target);
        var goal = caster.new EndIslandsEndermanSummonProjectileGoal();
        caster.tickCount = 400;
        helper.assertTrue(goal.canUse(), "Summon becomes available after its cooldown");
        goal.start();
        helper.assertTrue(caster.isPossessing(), "Windup must synchronize the possessing animation");
        for (int i = 0; i < 28; i++) goal.tick();
        goal.stop();
        helper.assertTrue(!caster.isPossessing(), "Summon must clear the animation state");
        helper.assertTrue(ally.getTarget() == target, "Nearby Endermen must join the attack");
        var bullets = helper.getLevel().getEntitiesOfClass(EnderBullet.class, caster.getBoundingBox().inflate(4));
        helper.assertTrue(bullets.size() == 3, "Completed summon must create three bullets");
        helper.assertTrue(bullets.stream().allMatch(bullet -> bullet.getOwner() == caster), "Bullets retain their owner");
        helper.assertTrue(!goal.canUse(), "Summon must respect its cooldown");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void interruptedSummonClearsAnimationWithoutFiring(GameTestHelper helper) {
        var caster = helper.spawn(ReduxEntities.END_ISLANDS_ENDERMAN, 1, 1, 1);
        var target = helper.spawn(EntityType.COW, 5, 1, 1);
        caster.setNoAi(true);
        target.setNoAi(true);
        caster.setTarget(target);
        var goal = caster.new EndIslandsEndermanSummonProjectileGoal();
        goal.start();
        goal.tick();
        caster.setTarget(null);
        goal.stop();
        helper.assertTrue(!caster.isPossessing(), "Losing a target must clear possessing");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(EnderBullet.class,
                caster.getBoundingBox().inflate(4)).isEmpty(), "Interrupted casts must not fire");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bulletsExpireAndCanBeDestroyed(GameTestHelper helper) {
        var bullet = helper.spawn(ReduxEntities.ENDER_BULLET, 1, 2, 1);
        bullet.tickCount = 400;
        bullet.tick();
        helper.assertTrue(bullet.isRemoved(), "Untargeted bullets must expire after 400 ticks");
        var other = helper.spawn(ReduxEntities.ENDER_BULLET, 3, 2, 1);
        other.hurt(helper.getLevel().damageSources().generic(), 1);
        helper.assertTrue(other.isRemoved(), "Attacking a bullet must destroy it");
        helper.succeed();
    }
}
