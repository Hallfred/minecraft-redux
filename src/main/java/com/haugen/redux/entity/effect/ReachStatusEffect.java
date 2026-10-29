package com.haugen.redux.entity.effect;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class ReachStatusEffect extends MobEffect {
    public ReachStatusEffect(MobEffectCategory statusEffectCategory, int color) {
        super(statusEffectCategory, color);
        this.addAttributeModifier(Attributes.BLOCK_INTERACTION_RANGE, MinecraftRedux.id("effect.reach"), 1, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return false;
    }
}