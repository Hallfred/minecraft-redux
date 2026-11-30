package com.haugen.redux.content.mobs;

import com.haugen.redux.entity.*;
import com.haugen.redux.entity.ai.goal.CampfireAvoidanceGoal;
import com.haugen.redux.registry.ReduxTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/** Shared predator/prey rules keep hunting, flight, and village protection consistent. */
public final class MobInteractions {
    private MobInteractions() { }

    public static boolean isMaulerPrey(LivingEntity prey) {
        return prey.getType().is(ReduxTags.EntityTypes.MAULER_PREY)
                && (!(prey instanceof Slime slime) || slime.getSize() == Slime.MIN_SIZE)
                && (!(prey instanceof Zombie zombie) || zombie.isBaby());
    }

    public static boolean isPredatorOf(LivingEntity predator, LivingEntity prey) {
        if (predator instanceof AlligatorEntity alligator)
            return !alligator.isBaby() && prey.getType().is(ReduxTags.EntityTypes.ALLIGATOR_HOSTILES);
        if (predator instanceof MaulerEntity mauler)
            return !mauler.isBaby() && !mauler.isBurrowedDown() && isMaulerPrey(prey);
        if (predator instanceof Catfish catfish)
            return !catfish.isBaby() && prey.isInWater() && prey.getType().is(ReduxTags.EntityTypes.CATFISH_HOSTILES);
        if (predator instanceof BarnacleEntity)
            return prey.isInWater() && prey.getType().is(ReduxTags.EntityTypes.BARNACLE_PREY);
        return false;
    }

    public static boolean threatensVillage(LivingEntity entity) {
        if (!(entity instanceof AlligatorEntity || entity instanceof MaulerEntity || entity instanceof Vulture)) return false;
        Mob mob = (Mob) entity;
        if (mob.isBaby()) return false;
        var target = mob.getTarget();
        return target instanceof AbstractVillager || target instanceof Player || target instanceof IronGolem;
    }

    public static void addGoals(Mob mob, GoalSelector goals, GoalSelector targets) {
        if (mob.level().isClientSide()) return;
        if (mob.getType().is(EntityTypeTags.UNDEAD)) goals.addGoal(1, new CampfireAvoidanceGoal(mob));
        if (mob instanceof IronGolem golem) {
            targets.addGoal(3, new NearestAttackableTargetGoal<>(golem, LivingEntity.class, 10, true, false,
                    MobInteractions::threatensVillage));
        }
        // Brain-driven frogs, crabs, and penguins manage their own navigation.
        if (mob instanceof PathfinderMob animal && (mob instanceof Animal || mob instanceof WaterAnimal)
                && !(mob instanceof Frog || mob instanceof CrabEntity || mob instanceof PenguinEntity)) {
            int priority = mob instanceof Rabbit ? 4 : 2;
            double speed = mob instanceof Rabbit ? 2.2 : mob instanceof Chicken ? 1.4 : 1.2;
            goals.addGoal(priority, new AvoidEntityGoal<>(animal, LivingEntity.class, 10, speed, speed,
                    predator -> isPredatorOf(predator, animal)) {
                @Override public boolean canUse() {
                    var type = animal.getType();
                    return (type.is(ReduxTags.EntityTypes.ALLIGATOR_HOSTILES)
                            || type.is(ReduxTags.EntityTypes.MAULER_PREY)
                            || type.is(ReduxTags.EntityTypes.CATFISH_HOSTILES)
                            || type.is(ReduxTags.EntityTypes.BARNACLE_PREY)) && super.canUse();
                }
            });
        }
    }
}
