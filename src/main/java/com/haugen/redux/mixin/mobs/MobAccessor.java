package com.haugen.redux.mixin.mobs;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mob.class)
public interface MobAccessor {

    @Invoker("getEquipmentDropChance")
    float friendsandfoes$getEquipmentDropChance(EquipmentSlot slot);

}
