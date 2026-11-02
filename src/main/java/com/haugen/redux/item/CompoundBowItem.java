package com.haugen.redux.item;

import com.haugen.redux.content.steel.SteelContent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CompoundBowItem extends BowItem {
    public static final int DRAW_TICKS = 30;
    public static final float VELOCITY_MULTIPLIER = 1.5F;

    public CompoundBowItem(Properties properties) {
        super(properties.durability(576));
    }

    public static int vanillaDrawTicks(int ticks) {
        return Math.max(0, ticks) * MAX_DRAW_DURATION / DRAW_TICKS;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTicks) {
        int duration = getUseDuration(stack, user);
        // Keep vanilla ammo, enchantment, critical-hit, sound and durability handling.
        super.releaseUsing(stack, level, user, duration - vanillaDrawTicks(duration - remainingTicks));
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity,
                                   float inaccuracy, float angle, LivingEntity target) {
        super.shootProjectile(shooter, projectile, index, velocity * VELOCITY_MULTIPLIER, inaccuracy, angle, target);
    }

    @Override
    public int getDefaultProjectileRange() {
        return 24;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(SteelContent.INGOT) || super.isValidRepairItem(stack, ingredient);
    }
}
