package com.haugen.redux.mixin;

import com.haugen.redux.content.food.FoodContent;
import com.haugen.redux.content.food.MealHealing;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class FoodHealingMixin implements MealHealing.Access {
    @Unique private MealHealing redux$meals;

    @Override public MealHealing redux$mealHealing() {
        if (redux$meals == null) redux$meals = new MealHealing();
        return redux$meals;
    }

    @Inject(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"))
    private void redux$foodEffects(Level level, ItemStack stack, FoodProperties food, CallbackInfoReturnable<ItemStack> cir) {
        FoodContent.consume((LivingEntity) (Object) this, stack);
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void redux$healMeals(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (redux$meals != null && !entity.level().isClientSide) {
            if (entity.isDeadOrDying()) redux$meals.clear(); else redux$meals.tick(entity);
        }
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void redux$convertFoodAndPotionRegeneration(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof Player player) || !effect.is(MobEffects.REGENERATION)) return;
        boolean usingFoodOrPotion = player.isUsingItem() && (player.getUseItem().has(net.minecraft.core.component.DataComponents.FOOD)
                || player.getUseItem().getItem() instanceof PotionItem);
        if (usingFoodOrPotion || source instanceof ThrownPotion || source instanceof AreaEffectCloud) {
            FoodContent.applyHealingEffect(entity, effect);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "heal(F)V", at = @At("HEAD"), cancellable = true)
    private void redux$hungerBlocksHealing(float health, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Player && entity.hasEffect(MobEffects.HUNGER)
                && entity.level().getDifficulty().getId() >= net.minecraft.world.Difficulty.NORMAL.getId()) ci.cancel();
    }
}
