package com.haugen.redux.content.enchantment;

import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class Leeching {
    public static final ResourceKey<Enchantment> ENCHANTMENT = ResourceKey.create(Registries.ENCHANTMENT,
            MinecraftRedux.id("leeching"));
    private static final TagKey<EntityType<?>> PREY =
            TagKey.create(Registries.ENTITY_TYPE, MinecraftRedux.id("leeching_prey"));
    private static final TagKey<Item> WEAPONS =
            TagKey.create(Registries.ITEM, MinecraftRedux.id("leeching_weapons"));
    private static final int COOLDOWN_TICKS = 100;
    private static final float HEALING = 2.0F;
    private static final AttachmentType<Boolean> FROM_SPAWNER =
            AttachmentRegistry.createPersistent(MinecraftRedux.id("from_spawner"), Codec.BOOL);
    private static final AttachmentType<Long> NEXT_HEAL =
            AttachmentRegistry.createPersistent(MinecraftRedux.id("next_leeching_heal"), Codec.LONG);

    private Leeching() {}

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(Leeching::onKill);
    }

    public static void markSpawnerSpawn(Entity entity) {
        entity.getSelfAndPassengers().filter(Enemy.class::isInstance)
                .forEach(part -> part.setAttached(FROM_SPAWNER, true));
    }

    private static void onKill(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof Enemy) || !victim.getType().is(PREY) || victim.getAttachedOrElse(FROM_SPAWNER, false)
                || !(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player
                || !source.is(DamageTypes.PLAYER_ATTACK) || !player.isAlive() || player.isSpectator()
                || player.getHealth() >= player.getMaxHealth()) return;

        var weapon = source.getWeaponItem();
        if (weapon == null || !weapon.is(WEAPONS) || !EnchantingCatalysts.mayEnchant(weapon)) return;
        var enchantment = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ENCHANTMENT);
        if (enchantment.isEmpty() || EnchantmentHelper.getItemEnchantmentLevel(enchantment.get(), weapon) <= 0) return;

        long tick = player.serverLevel().getServer().overworld().getGameTime();
        if (tick < player.getAttachedOrElse(NEXT_HEAL, 0L)) return;
        player.setAttached(NEXT_HEAL, tick + COOLDOWN_TICKS);
        player.heal(HEALING);
    }
}
