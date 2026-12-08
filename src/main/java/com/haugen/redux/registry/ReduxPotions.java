package com.haugen.redux.registry;

import com.haugen.redux.compat.version.VersionedRegistryHolder;
import com.haugen.redux.MinecraftRedux;
import com.teamresourceful.resourcefullib.common.registry.HolderRegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;


/**
 * @see net.minecraft.world.item.alchemy.Potions
 */
public final class ReduxPotions {
    public static final ResourcefulRegistry<Potion> POTIONS = ResourcefulRegistries.create(BuiltInRegistries.POTION, MinecraftRedux.MOD_ID);
    public static final HolderRegistryEntry<Potion> RESTORATION = POTIONS.registerHolder("restoration",
            () -> new Potion("restoration", new MobEffectInstance(ReduxStatusEffects.RESTORATION.holder(), 1)));


    public static final HolderRegistryEntry<Potion> REACHING = POTIONS.registerHolder("reaching", () -> new Potion("reaching", new MobEffectInstance(VersionedRegistryHolder.get(ReduxStatusEffects.REACH), 3600 * 20)));
    public static final HolderRegistryEntry<Potion> LONG_REACHING = POTIONS.registerHolder("long_reaching", () -> new Potion("reaching", new MobEffectInstance(VersionedRegistryHolder.get(ReduxStatusEffects.REACH), (3600 * 2) * 20)));
    public static final HolderRegistryEntry<Potion> STRONG_REACHING = POTIONS.registerHolder("strong_reaching", () -> new Potion("reaching", new MobEffectInstance(VersionedRegistryHolder.get(ReduxStatusEffects.REACH), (3600 / 2) * 20, 1)));

    public static final HolderRegistryEntry<Potion> GLIDING = POTIONS.registerHolder("gliding", () -> new Potion("gliding", new MobEffectInstance(VersionedRegistryHolder.get(ReduxStatusEffects.GLIDE), 180 * 20)));
    public static final HolderRegistryEntry<Potion> LONG_GLIDING = POTIONS.registerHolder("long_gliding", () -> new Potion("gliding", new MobEffectInstance(VersionedRegistryHolder.get(ReduxStatusEffects.GLIDE), ((int) (180 * 2.66666666667) * 20))));
    public static final HolderRegistryEntry<Potion> STRONG_GLIDING = POTIONS.registerHolder("strong_gliding", () -> new Potion("gliding", new MobEffectInstance(VersionedRegistryHolder.get(ReduxStatusEffects.GLIDE), (180 / 2) * 20, 1)));

}
