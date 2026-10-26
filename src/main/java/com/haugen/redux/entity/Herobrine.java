package com.haugen.redux.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * A temporary, silent observer. Never participates in combat or ordinary mob spawning.
 */
public final class Herobrine extends Mob {
    private UUID observer;
    private int watchedTicks;
    private int hiddenTicks;

    public Herobrine(EntityType<? extends Herobrine> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setSilent(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0);
    }

    public void watch(Player player) {
        observer = player.getUUID();
        face(player);
        // Also initialize the previous rotations so the first rendered frame faces the observer.
        yRotO = getYRot();
        xRotO = getXRot();
        yBodyRotO = yBodyRot;
        yHeadRotO = yHeadRot;
    }

    private void face(Player player) {
        Vec3 direction = player.getEyePosition().subtract(getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        setYRot(yaw);
        setXRot((float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        Player player = observer == null ? level.getNearestPlayer(this, 96) : level.getPlayerByUUID(observer);
        if (player == null || !player.isAlive() || player.isSpectator() || tickCount >= 240
                || distanceToSqr(player) > 96 * 96) {
            discard();
            return;
        }
        face(player);
        // Other players cannot walk up to an apparition intended for somebody else either.
        for (Player other : level.players()) {
            if (other.isAlive() && !other.isSpectator() && distanceToSqr(other) < 24 * 24) {
                discard();
                return;
            }
        }
        boolean visible = player.hasLineOfSight(this);
        hiddenTicks = visible ? 0 : hiddenTicks + 1;
        Vec3 toward = getEyePosition().subtract(player.getEyePosition()).normalize();
        boolean looking = visible && player.getViewVector(1).dot(toward) > 0.995;
        watchedTicks = looking ? watchedTicks + 1 : 0;
        if (watchedTicks >= 40 || hiddenTicks >= 20) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) discard();
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
