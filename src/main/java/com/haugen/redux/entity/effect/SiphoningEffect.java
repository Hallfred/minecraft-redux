package com.haugen.redux.entity.effect;

import com.haugen.redux.MinecraftRedux;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class SiphoningEffect extends MobEffect {
    private static final int MAX_AMPLIFIER = 2;

    public SiphoningEffect() {
        super(MobEffectCategory.HARMFUL, 0x70536F);
        addAttributeModifier(Attributes.MAX_HEALTH, MinecraftRedux.id("siphoning"), -0.20,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(attributes, Math.min(amplifier, MAX_AMPLIFIER));
    }

    @Override
    public void createModifiers(int amplifier, BiConsumer<Holder<Attribute>, AttributeModifier> output) {
        super.createModifiers(Math.min(amplifier, MAX_AMPLIFIER), output);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide() && entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }
}
