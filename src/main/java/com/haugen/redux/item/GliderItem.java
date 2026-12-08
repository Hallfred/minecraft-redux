package com.haugen.redux.item;

import com.haugen.redux.registry.ReduxItems;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class GliderItem extends Item {
    private static final double DESCENT_SPEED = 0.16;
    private static final double STEERING_SPEED = 0.26;

    public GliderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!canGlide(player)) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72_000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingTicks) {
        if (!canGlide(user)) {
            user.stopUsingItem();
            return;
        }

        var motion = user.getDeltaMovement();
        // Server players report descent through fall distance even when their local velocity is zero.
        if (motion.y >= 0 && (level.isClientSide() || user.fallDistance <= 0)) return;
        if (motion.y < 0) {
            double yaw = user.getYRot() * Mth.DEG_TO_RAD;
            user.setDeltaMovement(Mth.lerp(0.20, motion.x, -Math.sin(yaw) * STEERING_SPEED),
                    Math.max(-DESCENT_SPEED, motion.y),
                    Mth.lerp(0.20, motion.z, Math.cos(yaw) * STEERING_SPEED));
        }
        user.resetFallDistance();
        if (!level.isClientSide() && remainingTicks % 20 == 0) {
            stack.hurtAndBreak(1, user, LivingEntity.getSlotForHand(user.getUsedItemHand()));
        }
    }

    private static boolean canGlide(LivingEntity user) {
        return !user.onGround() && !user.isPassenger() && !user.isFallFlying() && !user.isInWaterOrBubble()
                && !user.isInLava() && !user.onClimbable() && !user.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION)
                && (!(user instanceof Player player) || !player.getAbilities().flying);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(ReduxItems.CLOTH.get()) || super.isValidRepairItem(stack, ingredient);
    }
}
