package com.haugen.redux;

import com.haugen.redux.block.AlligatorEggBlock;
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
    public void removedWildlifeAndEquipmentAreNotRegistered(GameTestHelper helper) {
        for (String id : List.of("tortoise", "lizard_tail"))
            helper.assertTrue(!net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(MinecraftRedux.id(id)),
                    "Removed entity remains registered: " + id);
        for (String id : List.of("tortoise_egg", "tortoise_spawn_egg", "mega_fern", "iron_nautilus_armor",
                "golden_nautilus_armor", "diamond_nautilus_armor", "netherite_nautilus_armor"))
            helper.assertTrue(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(MinecraftRedux.id(id)),
                    "Removed item remains registered: " + id);
        for (String id : List.of("tortoise_egg", "mega_fern"))
            helper.assertTrue(!net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(MinecraftRedux.id(id)),
                    "Removed block remains registered: " + id);
        helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(MinecraftRedux.id("lizard_tail")),
                "The lizard tail food item must remain available");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wildlifeHasAttributesAndSaves(GameTestHelper helper) {
        for (EntityType<? extends Mob> type : List.of(ReduxEntities.BASS, ReduxEntities.CATFISH,
                ReduxEntities.LIZARD, ReduxEntities.VULTURE,
                ReduxEntities.ALLIGATOR)) {
            Mob mob = type.create(helper.getLevel());
            helper.assertTrue(mob != null && mob.getMaxHealth() > 0, "Missing attributes for " + type);
            assert mob != null;
            helper.assertTrue(mob.save(new CompoundTag()), "Cannot save " + type);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lizardDropsTailItemOnlyOnDeath(GameTestHelper helper) {
        Lizard lizard = helper.spawn(ReduxEntities.LIZARD, new BlockPos(2, 2, 2));
        lizard.setNoAi(true);
        lizard.setVariant(3);
        lizard.hurt(helper.getLevel().damageSources().generic(), 5);
        var box = lizard.getBoundingBox().inflate(2);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).isEmpty(),
                "An injured living lizard must not drop a tail");
        lizard.invulnerableTime = 0;
        lizard.hurt(helper.getLevel().damageSources().generic(), 100);
        var tails = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box,
                item -> item.getItem().is(com.haugen.redux.registry.ReduxItems.LIZARD_TAIL));
        helper.assertTrue(!lizard.isAlive() && tails.stream().mapToInt(item -> item.getItem().getCount()).sum() == 1,
                "A dead lizard must drop exactly one tail item through its loot table");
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
    public void alligatorEggsHatchIntoAlligators(GameTestHelper helper) {
        long seed = 0;
        while (RandomSource.create(seed).nextInt(500) != 0) seed++;
        var pos = new BlockPos(2, 1, 2);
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
