package com.haugen.redux;

import com.haugen.redux.content.mobs.MobInteractions;
import com.haugen.redux.mixin.mobs.MobAccessor;
import com.haugen.redux.registry.FriendsAndFoesEntityTypes;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.registry.tag.FriendsAndFoesTags;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;
import java.util.List;

public class MobInteractionsGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void villagersRememberAdultAlligatorsAsDanger(GameTestHelper helper) {
        var villager = helper.spawn(EntityType.VILLAGER, 1, 1, 1);
        var alligator = helper.spawn(ReduxEntities.ALLIGATOR, 3, 1, 1);
        villager.setNoAi(true);
        alligator.setNoAi(true);
        var sensor = new VillagerHostilesSensor();
        villager.getBrain().setMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                new NearestVisibleLivingEntities(villager, List.of(alligator)));
        for (int i = 0; i < 40; i++) sensor.tick(helper.getLevel(), villager);
        helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE).orElse(null) == alligator,
                "Villager panic must receive the nearby adult alligator through its real sensor");
        alligator.setBaby(true);
        for (int i = 0; i < 40; i++) sensor.tick(helper.getLevel(), villager);
        helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE).isEmpty(),
                "Baby alligators should not frighten villagers");
        alligator.setBaby(false);
        alligator.setPos(villager.getX() + 14, villager.getY(), villager.getZ());
        for (int i = 0; i < 40; i++) sensor.tick(helper.getLevel(), villager);
        helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE).isEmpty(),
                "Distant alligators should not cause perpetual panic");
        var peaceful = List.of(FriendsAndFoesEntityTypes.MOOBLOOM.get().create(helper.getLevel()),
                FriendsAndFoesEntityTypes.GLARE.get().create(helper.getLevel()),
                FriendsAndFoesEntityTypes.COPPER_GOLEM.get().create(helper.getLevel()),
                FriendsAndFoesEntityTypes.TUFF_GOLEM.get().create(helper.getLevel()));
        for (var neighbor : peaceful) neighbor.setPos(villager.getX() + 2, villager.getY(), villager.getZ());
        villager.getBrain().setMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                new NearestVisibleLivingEntities(villager, List.copyOf(peaceful)));
        for (int i = 0; i < 40; i++) sensor.tick(helper.getLevel(), villager);
        helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.NEAREST_HOSTILE).isEmpty(),
                "Peaceful animals, glares, and small golems must remain welcome in villages");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wildlifeThreatsRespectAgeAndPreySpecies(GameTestHelper helper) {
        var level = helper.getLevel();
        var alligator = ReduxEntities.ALLIGATOR.create(level);
        var chicken = EntityType.CHICKEN.create(level);
        var mauler = FriendsAndFoesEntityTypes.MAULER.get().create(level);
        var lizard = ReduxEntities.LIZARD.create(level);
        var cow = EntityType.COW.create(level);
        helper.assertTrue(MobInteractions.isPredatorOf(alligator, chicken), "Livestock recognize adult alligators");
        alligator.setBaby(true);
        helper.assertTrue(!MobInteractions.isPredatorOf(alligator, chicken), "Babies are not livestock predators");
        helper.assertTrue(MobInteractions.isPredatorOf(mauler, lizard), "Maulers hunt small reptiles");
        helper.assertTrue(!MobInteractions.isPredatorOf(mauler, cow), "Maulers must not terrorize animals outside their diet");
        var zombie = EntityType.ZOMBIE.create(level);
        helper.assertTrue(!MobInteractions.isMaulerPrey(zombie), "Adult zombies are too large for maulers");
        zombie.setBaby(true);
        helper.assertTrue(MobInteractions.isMaulerPrey(zombie), "Baby zombies retain their prey interaction");
        var slime = EntityType.SLIME.create(level);
        slime.setSize(1, true);
        helper.assertTrue(MobInteractions.isMaulerPrey(slime), "Small slimes are edible");
        slime.setSize(4, true);
        helper.assertTrue(!MobInteractions.isMaulerPrey(slime), "Large slimes are not prey");
        for (Mob prey : List.of(chicken, cow, lizard, ReduxEntities.BASS.create(level), EntityType.RABBIT.create(level)))
            helper.assertTrue(((MobAccessor) prey).redux$getGoals().getAvailableGoals().stream()
                    .anyMatch(goal -> goal.getGoal() instanceof AvoidEntityGoal<?>), "Missing actual flight goal: " + prey.getType());
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void golemsDefendVillagersWithoutHuntingPeacefulWildlife(GameTestHelper helper) {
        var level = helper.getLevel();
        var alligator = helper.spawn(ReduxEntities.ALLIGATOR, 3, 1, 1);
        var villager = helper.spawn(EntityType.VILLAGER, 2, 1, 1);
        alligator.setNoAi(true);
        villager.setNoAi(true);
        helper.assertTrue(!MobInteractions.threatensVillage(alligator), "Resting wildlife should not be culled by golems");
        alligator.setTarget(villager);
        helper.assertTrue(MobInteractions.threatensVillage(alligator), "Golems recognize a predator attacking a villager");
        var golem = helper.spawn(EntityType.IRON_GOLEM, 1, 1, 1);
        golem.setNoAi(true);
        for (int i = 0; i < 100 && golem.getTarget() != alligator; i++)
            for (var wrapped : ((MobAccessor) golem).redux$getTargets().getAvailableGoals())
                if (wrapped.getGoal() instanceof NearestAttackableTargetGoal<?> goal && goal.canUse()) goal.start();
        helper.assertTrue(golem.getTarget() == alligator, "The real golem goal must acquire the predator attacking its villager");
        alligator.setBaby(true);
        helper.assertTrue(!MobInteractions.threatensVillage(alligator), "Babies should not be hunted by golems");
        helper.assertTrue(ReduxEntities.NAUTILUS.is(FriendsAndFoesTags.BARNACLE_AVOID_TARGETS),
                "Barnacles must recognize Redux nautiluses rather than an absent vanilla ID");
        helper.assertTrue(ReduxEntities.BASS.is(FriendsAndFoesTags.BARNACLE_PREY), "Barnacles recognize new fish");
        helper.succeed();
    }
}
