package com.haugen.redux.mixin;

import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ZombieArmorPiercingMixin {
    @Inject(
            method = "getDamageAfterArmorAbsorb",
            at = @At("RETURN"),
            cancellable = true
    )
    private void redux$weakenArmorForZombieMelee(DamageSource source, float damage,
                                                  CallbackInfoReturnable<Float> cir) {
        LivingEntity victim = (LivingEntity) (Object) this;
        Entity attacker = source.getEntity();
        if (victim instanceof Player
                && attacker != null
                && attacker.getType().is(EntityTypeTags.ZOMBIES)
                && source.getDirectEntity() == attacker) {
            cir.setReturnValue(CombatRules.getDamageAfterAbsorb(victim, damage, source,
                    victim.getArmorValue() * 0.9F,
                    (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS)));
        }
    }
}