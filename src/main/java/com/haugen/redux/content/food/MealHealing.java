package com.haugen.redux.content.food;

import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayDeque;
import java.util.Deque;

/** Queues finite food and potion healing without allowing meals to burst. */
public final class MealHealing {
    private final Deque<Meal> remaining = new ArrayDeque<>();

    public void add(int health) {
        add(health, 12);
    }

    public void add(int health, int interval) {
        if (health > 0) remaining.add(new Meal(health, interval));
    }

    public void clear() { remaining.clear(); }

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
