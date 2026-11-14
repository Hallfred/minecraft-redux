package com.haugen.redux;

import com.haugen.redux.content.mobs.MobInteractions;
import com.haugen.redux.registry.ReduxEntities;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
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
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wildlifeThreatsRespectAgeAndPreySpecies(GameTestHelper helper) {
        var level = helper.getLevel();
        var alligator = ReduxEntities.ALLIGATOR.create(level);
        var chicken = EntityType.CHICKEN.create(level);
        var mauler = ReduxEntities.MAULER.get().create(level);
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
        helper.succeed();
    }

}
