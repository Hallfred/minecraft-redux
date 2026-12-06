package com.haugen.redux.content.food;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayDeque;
import java.util.Deque;

/** Processes one meal's healing at a time. */
public final class MealHealing {
    private final Deque<Meal> remaining = new ArrayDeque<>();

    public void add(int health) {
        add(health, 12);
    }

    public void add(int health, int interval) {
        if (health > 0) remaining.add(new Meal(health, interval));
    }

    public void clear() { remaining.clear(); }

    public ListTag save() {
        ListTag meals = new ListTag();
        for (Meal meal : remaining) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("health", meal.health);
            entry.putInt("interval", meal.interval);
            entry.putInt("ticks", meal.ticks);
            meals.add(entry);
        }
        return meals;
    }

    public void load(ListTag meals) {
        clear();
        for (int i = 0; i < meals.size(); i++) {
            CompoundTag entry = meals.getCompound(i);
            int health = entry.getInt("health");
            int interval = entry.getInt("interval");
            int ticks = entry.getInt("ticks");
            if (health <= 0 || interval <= 0 || ticks < 0 || ticks >= interval) continue;

            Meal meal = new Meal(health, interval);
            meal.ticks = ticks;
            remaining.addLast(meal);
        }
    }

    public void tick(LivingEntity entity) {
        Meal meal = remaining.peekFirst();
        if (meal == null || ++meal.ticks < meal.interval) return;
        meal.ticks = 0;
        entity.heal(1);
        if (--meal.health == 0) remaining.removeFirst();
    }

    private static final class Meal {
        private int health;
        private final int interval;
        private int ticks;
        private Meal(int health, int interval) { this.health = health; this.interval = interval; }
    }

    public interface Access {
        MealHealing redux$mealHealing();
    }
}
