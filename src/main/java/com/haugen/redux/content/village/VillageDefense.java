package com.haugen.redux.content.village;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.raid.Raider;

public final class VillageDefense {
    private static final double WITNESS_RANGE_SQUARED = 12.0 * 12.0;
    private static final int DEFENSE_GOSSIP = 4;

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(VillageDefense::rememberDefense);
    }

    private static void rememberDefense(LivingEntity defeated, DamageSource damage) {
        if (!(damage.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()
                || !(defeated instanceof Mob mob) || !(mob instanceof Raider || mob.getType().is(EntityTypeTags.ZOMBIES))
                || !(mob.getTarget() instanceof Villager villager)) return;

        var level = player.serverLevel();
        if (villager.level() != level || mob.level() != level || !villager.isAlive() || villager.isSleeping()
                || !level.isVillage(villager.blockPosition()) || !level.isVillage(mob.blockPosition())
                || villager.distanceToSqr(player) > WITNESS_RANGE_SQUARED
                || villager.distanceToSqr(mob) > WITNESS_RANGE_SQUARED
                || !villager.hasLineOfSight(player) || !villager.hasLineOfSight(mob)) return;

        villager.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, DEFENSE_GOSSIP);
    }

    private VillageDefense() {}
}
