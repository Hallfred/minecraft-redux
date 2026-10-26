package com.haugen.redux;

import com.haugen.redux.block.AlligatorEggBlock;
import com.haugen.redux.block.TortoiseEggBlock;
import com.haugen.redux.entity.*;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxEntities;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class WildlifeGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void wildlifeHasAttributesAndSaves(GameTestHelper helper) {
        for (EntityType<? extends Mob> type : List.of(ReduxEntities.BASS, ReduxEntities.CATFISH,
                ReduxEntities.LIZARD, ReduxEntities.LIZARD_TAIL, ReduxEntities.TORTOISE, ReduxEntities.VULTURE,
                ReduxEntities.ALLIGATOR)) {
            Mob mob = type.create(helper.getLevel());
            helper.assertTrue(mob != null && mob.getMaxHealth() > 0, "Missing attributes for " + type);
            assert mob != null;
            helper.assertTrue(mob.save(new CompoundTag()), "Cannot save " + type);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lizardDropsOneTailAndKeepsRegrowthDelayOnLoad(GameTestHelper helper) {
        Lizard lizard = helper.spawn(ReduxEntities.LIZARD, new BlockPos(2, 2, 2));
        lizard.setNoAi(true);
        lizard.setVariant(3);
        lizard.hurt(helper.getLevel().damageSources().generic(), 5);
        var tails = helper.getLevel().getEntitiesOfClass(LizardTail.class, lizard.getBoundingBox().inflate(2));
        helper.assertTrue(!lizard.hasTail() && tails.size() == 1 && tails.getFirst().getVariant() == 3,
                "An injured lizard must shed one matching tail");
        CompoundTag saved = new CompoundTag();
        lizard.saveWithoutId(saved);
        Lizard restored = ReduxEntities.LIZARD.create(helper.getLevel());
        restored.load(saved);
        restored.aiStep();
        helper.assertTrue(!restored.hasTail(), "Loading must preserve the tail regrowth delay");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void catfishHuntingCooldownExpiresAfterLoading(GameTestHelper helper) {
        Catfish fish = ReduxEntities.CATFISH.create(helper.getLevel());
        fish.setNoAi(true);
        fish.setKillCooldown(3);
        CompoundTag saved = new CompoundTag();
        fish.saveWithoutId(saved);
        Catfish restored = ReduxEntities.CATFISH.create(helper.getLevel());
        restored.load(saved);
        helper.assertTrue(restored.getKillCooldown() == 3, "Hunting cooldown must survive loading");
        for (int i = 0; i < 4; i++) restored.aiStep();
        helper.assertTrue(restored.getKillCooldown() == 0, "Catfish must be able to hunt again after resting");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void reptileEggsHatchIntoTheirOwnSpecies(GameTestHelper helper) {
        long seed = 0;
        while (RandomSource.create(seed).nextInt(500) != 0) seed++;
        var pos = new BlockPos(2, 1, 2);
        var tortoiseEggs = ReduxBlocks.TORTOISE_EGG.defaultBlockState()
                .setValue(TurtleEggBlock.HATCH, 2).setValue(TurtleEggBlock.EGGS, 2)
                .setValue(TortoiseEggBlock.VARIANT, 2);
        helper.setBlock(pos, tortoiseEggs);
        ((TortoiseEggBlock) ReduxBlocks.TORTOISE_EGG).randomTick(tortoiseEggs, helper.getLevel(),
                helper.absolutePos(pos), RandomSource.create(seed));
        var tortoises = helper.getLevel().getEntitiesOfClass(Tortoise.class, new AABB(helper.absolutePos(pos)).inflate(2));
        helper.assertTrue(tortoises.size() == 2 && tortoises.stream().allMatch(mob -> mob.isBaby() && mob.getVariant() == 2),
                "Tortoise eggs must hatch matching babies");
        var alligatorEggs = ReduxBlocks.ALLIGATOR_EGG.defaultBlockState()
                .setValue(TurtleEggBlock.HATCH, 2).setValue(TurtleEggBlock.EGGS, 2);
        helper.setBlock(pos, alligatorEggs);
        ((AlligatorEggBlock) ReduxBlocks.ALLIGATOR_EGG).randomTick(alligatorEggs, helper.getLevel(),
                helper.absolutePos(pos), RandomSource.create(seed));
        var alligators = helper.getLevel().getEntitiesOfClass(AlligatorEntity.class, new AABB(helper.absolutePos(pos)).inflate(2));
        helper.assertTrue(alligators.size() == 2 && alligators.stream().allMatch(AlligatorEntity::isBaby),
                "Alligator eggs must hatch alligators");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creepersReceiveAdditionalAvoidanceGoal(GameTestHelper helper) {
        var creeper = new InspectableCreeper(helper.getLevel());
        helper.assertTrue(creeper.avoidanceGoalCount() == 3,
                "Creepers must avoid Catfish as well as vanilla cats and ocelots");
        helper.succeed();
    }

    private static final class InspectableCreeper extends Creeper {
        private InspectableCreeper(Level level) {
            super(EntityType.CREEPER, level);
        }

        private long avoidanceGoalCount() {
            return goalSelector.getAvailableGoals().stream()
                    .filter(goal -> goal.getGoal() instanceof AvoidEntityGoal<?>).count();
        }
    }
}
