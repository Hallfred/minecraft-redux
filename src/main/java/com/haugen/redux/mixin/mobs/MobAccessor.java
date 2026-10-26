package com.haugen.redux.mixin.mobs;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.gen.Accessor;
import net.minecraft.world.entity.ai.goal.GoalSelector;

@Mixin(Mob.class)
public interface MobAccessor {
    @Accessor("goalSelector")
    GoalSelector redux$getGoals();

    @Accessor("targetSelector")
    GoalSelector redux$getTargets();

    @Invoker("getEquipmentDropChance")
    float friendsandfoes$getEquipmentDropChance(EquipmentSlot slot);

}
