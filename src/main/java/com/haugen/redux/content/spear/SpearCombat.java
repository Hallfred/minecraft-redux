// Adapted from VanillaBackport's PiercingWeapon, KineticWeapon and Lunge effects. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.content.spear;

import com.haugen.redux.item.SpearItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class SpearCombat {
    private static final Map<LivingEntity, Map<UUID, Integer>> CONTACTS = new WeakHashMap<>();

    private SpearCombat() {
    }

    public static void clearContacts(LivingEntity user) {
        CONTACTS.remove(user);
    }

    public static boolean jab(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (!(player.level() instanceof ServerLevel) || !player.isAlive() || player.isSpectator() || player.isUsingItem()
                || !(stack.getItem() instanceof SpearItem spear) || player.getAttackStrengthScale(0.5F) < 0.99F)
            return false;
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean hit = false;
        for (Entity target : targets(player)) {
            hit |= strike(player, stack, EquipmentSlot.MAINHAND, target, damage, true, true, false);
            if (stack.isEmpty()) break;
        }
        applyLunge(player, stack);
        player.resetAttackStrengthTicker();
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SpearContent.sound(spear, "attack"), player.getSoundSource(), 1, 1);
        if (hit)
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SpearContent.sound(spear, "hit"), player.getSoundSource(), 1, 1);
        player.awardStat(Stats.ITEM_USED.get(spear));
        return true;
    }

    public static boolean applyLunge(Player player, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel) || !(stack.getItem() instanceof SpearItem) || player.isPassenger()
                || player.isFallFlying() || player.getAbilities().flying || (!player.isCreative() && player.getFoodData().getFoodLevel() < 7))
            return false;
        var enchantment = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(SpearContent.LUNGE);
        int level = enchantment.map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack)).orElse(0);
        if (level <= 0) return false;
        level = Math.min(level, 3);
        Vec3 look = player.getLookAngle();
        player.addDeltaMovement(new Vec3(look.x, 0, look.z).scale(0.458 * level));
        player.hasImpulse = true;
        player.hurtMarked = true;
        if (player instanceof ServerPlayer serverPlayer)
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(player));
        if (!player.isCreative()) player.causeFoodExhaustion(4.0F * level);
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SpearContent.lungeSound(level), player.getSoundSource(), 1, 1);
        return true;
    }

    public static void charge(LivingEntity user, ItemStack stack, SpearItem spear, int elapsed) {
        var settings = spear.settings();
        int ticks = elapsed - (int) (settings.delaySeconds() * 20);
        if (!(user.level() instanceof ServerLevel) || ticks < 0) return;
        double speed = motion(user).dot(user.getLookAngle()) * 20;
        double factor = user instanceof Player ? 1 : 0.2;
        var contacts = CONTACTS.computeIfAbsent(user, ignored -> new HashMap<>());
        contacts.entrySet().removeIf(entry -> user.tickCount - entry.getValue() >= 10);
        boolean hit = false;
        EquipmentSlot hand = user.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        for (Entity target : targets(user)) {
            if (contacts.containsKey(target.getUUID())) continue;
            contacts.put(target.getUUID(), user.tickCount);
            double relativeSpeed = Math.max(0, speed - motion(target).dot(user.getLookAngle()) * 20);
            boolean dismount = ticks <= settings.dismountSeconds() * 20 && speed >= settings.dismountSpeed() * factor;
            boolean knockback = ticks <= settings.knockbackSeconds() * 20 && speed >= 5.1 * factor;
            boolean damage = ticks <= settings.damageSeconds() * 20 && relativeSpeed >= 4.6 * factor;
            if (!dismount && !knockback && !damage) continue;
            double base = user.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? user.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) : 1;
            float amount = (float) base + (float) Math.floor(relativeSpeed * settings.damageMultiplier());
            hit |= strike(user, stack, hand, target, amount, damage, knockback, dismount);
            if (stack.isEmpty()) break;
        }
        if (hit)
            user.level().playSound(null, user.getX(), user.getY(), user.getZ(), SpearContent.sound(spear, "hit"), user.getSoundSource(), 1, 1);
    }

    private static Vec3 motion(Entity entity) {
        if (entity.isPassenger()) entity = entity.getRootVehicle();
        Vec3 sampled = ((SpearMotion) entity).redux$spearMotion();
        Vec3 known = entity.getKnownMovement();
        if (known.lengthSqr() > 16) known = Vec3.ZERO;
        return sampled.lengthSqr() > known.lengthSqr() ? sampled : known;
    }

    public static List<Entity> targets(LivingEntity attacker) {
        double min = attacker instanceof Player ? 2 : 1;
        double max = attacker instanceof Player player ? (player.isCreative() ? 6.5 : 4.5) : 2.25;
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = attacker.getLookAngle();
        Vec3 from = eye.add(look.scale(min));
        Vec3 end = eye.add(look.scale(max));
        var wall = attacker.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        if (eye.distanceToSqr(end) < min * min) return List.of();
        List<Entity> result = new ArrayList<>();
        for (Entity target : attacker.level().getEntities(attacker, new AABB(from, end).inflate(1), entity -> canHit(attacker, entity))) {
            AABB box = target.getBoundingBox().inflate(0.125);
            Optional<Vec3> hit = box.contains(from) ? Optional.of(from) : box.clip(from, end);
            if (hit.isEmpty()) continue;
            Vec3 surface = target.getBoundingBox().getCenter();
            var obstruction = attacker.level().clip(new ClipContext(hit.get(), surface, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker));
            if (obstruction.getType() == HitResult.Type.MISS || target.getBoundingBox().contains(obstruction.getLocation()))
                result.add(target);
        }
        result.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(attacker)));
        return result;
    }

    private static boolean canHit(LivingEntity attacker, Entity target) {
        if (!target.isAlive() || target.isInvulnerable() || !target.canBeHitByProjectile()
                || attacker.isPassengerOfSameVehicle(target) || !attacker.level().getWorldBorder().isWithinBounds(target.blockPosition()))
            return false;
        if (attacker instanceof Player player && target instanceof Player victim) {
            if (victim.isSpectator() || !player.canHarmPlayer(victim)) return false;
            return !(player.level() instanceof ServerLevel level) || level.getServer().isPvpAllowed();
        }
        return true;
    }

    private static boolean strike(LivingEntity attacker, ItemStack stack, EquipmentSlot hand, Entity target,
                                  float damage, boolean dealsDamage, boolean knockback, boolean dismount) {
        ServerLevel level = (ServerLevel) attacker.level();
        var source = attacker instanceof Player player ? attacker.damageSources().playerAttack(player) : attacker.damageSources().mobAttack(attacker);
        if (!target.isAttackable() || target.skipAttackInteraction(attacker)) return false;
        float enchanted = EnchantmentHelper.modifyDamage(level, stack, target, source, damage);
        boolean hurt = dealsDamage && target.hurt(source, enchanted);
        boolean moved = false;
        if (knockback && target instanceof LivingEntity living) {
            Vec3 look = attacker.getLookAngle();
            living.knockback(0.4, -look.x, -look.z);
            moved = true;
        }
        if (dismount && target.isPassenger()) {
            target.stopRiding();
            moved = true;
        }
        if (hurt) {
            EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, stack);
            if (target instanceof LivingEntity living) attacker.setLastHurtMob(living);
            stack.hurtAndBreak(1, attacker, hand);
            if (attacker instanceof Player player) player.causeFoodExhaustion(0.1F);
        }
        return hurt || moved;
    }
}
