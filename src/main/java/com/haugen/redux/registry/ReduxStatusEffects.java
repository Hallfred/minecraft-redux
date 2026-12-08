package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.effect.PenguinsGlideStatusEffect;
import com.haugen.redux.entity.effect.ReachStatusEffect;
import com.haugen.redux.entity.effect.RestorationEffect;
import com.haugen.redux.entity.effect.SiphoningEffect;
import com.teamresourceful.resourcefullib.common.registry.HolderRegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * @see net.minecraft.world.effect.MobEffects
 */
public final class ReduxStatusEffects {
    public static final ResourcefulRegistry<MobEffect> STATUS_EFFECTS = ResourcefulRegistries.create(BuiltInRegistries.MOB_EFFECT, MinecraftRedux.MOD_ID);

    public static final HolderRegistryEntry<MobEffect> GLIDE = STATUS_EFFECTS.registerHolder("glide", () -> new PenguinsGlideStatusEffect(MobEffectCategory.BENEFICIAL, 0x745784));
    public static final HolderRegistryEntry<MobEffect> PENGUINS_GLIDE = STATUS_EFFECTS.registerHolder("penguins_glide", () -> new PenguinsGlideStatusEffect(MobEffectCategory.BENEFICIAL, 0x745784));
    public static final HolderRegistryEntry<MobEffect> REACH = STATUS_EFFECTS.registerHolder("reach", () -> new ReachStatusEffect(MobEffectCategory.BENEFICIAL, 0xFE984B));
    public static final HolderRegistryEntry<MobEffect> SIPHONING = STATUS_EFFECTS.registerHolder("siphoning", SiphoningEffect::new);
    public static final HolderRegistryEntry<MobEffect> RESTORATION = STATUS_EFFECTS.registerHolder("restoration", RestorationEffect::new);
}
