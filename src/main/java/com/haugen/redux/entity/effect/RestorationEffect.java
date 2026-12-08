package com.haugen.redux.entity.effect;

import com.haugen.redux.registry.ReduxStatusEffects;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public final class RestorationEffect extends InstantenousMobEffect {
    public RestorationEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xD6D8A7);
    }

    @Override
    public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity attacker, LivingEntity target,
                                        int amplifier, double proximity) {
        onEffectStarted(target, amplifier);
    }

    @Override
    public void onEffectStarted(LivingEntity target, int amplifier) {
        if (!target.level().isClientSide()) target.removeEffect(ReduxStatusEffects.SIPHONING.holder());
    }

    @Override
    public boolean applyEffectTick(LivingEntity target, int amplifier) {
        return false;
    }
}
