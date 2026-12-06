package com.haugen.redux.mixin;

import com.haugen.redux.content.food.FoodContent;
import com.haugen.redux.content.food.MealHealing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class FoodHealingMixin implements MealHealing.Access {
    @Unique private static final String MEAL_HEALING_TAG = "reduxMealHealing";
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

    @Inject(method = "die", at = @At("HEAD"))
    private void redux$clearMealsOnDeath(DamageSource source, CallbackInfo ci) {
        if (redux$meals != null) redux$meals.clear();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void redux$saveMeals(CompoundTag tag, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player && player.isAlive() && redux$meals != null) {
            var meals = redux$meals.save();
            if (!meals.isEmpty()) tag.put(MEAL_HEALING_TAG, meals);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void redux$loadMeals(CompoundTag tag, CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayer player)) return;

        var meals = tag.getList(MEAL_HEALING_TAG, Tag.TAG_COMPOUND);
        if (player.isAlive() && !meals.isEmpty()) {
            redux$mealHealing().load(meals);
        } else if (redux$meals != null) {
            redux$meals.clear();
        }
    }
}
