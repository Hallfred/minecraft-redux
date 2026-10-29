package com.haugen.redux.content.food;

import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayList;

/** Each meal retains its own twelve-tick healing cadence, including repeated meals. */
public final class MealHealing {
    private final ArrayList<Meal> remaining = new ArrayList<>();

    public void add(int health) {
        add(health, 12);
    }

    public void add(int health, int interval) {
        if (health > 0) remaining.add(new Meal(health, interval));
    }

    public void clear() { remaining.clear(); }

    public void tick(LivingEntity entity) {
        for (int i = remaining.size() - 1; i >= 0; i--) {
            Meal meal = remaining.get(i);
            if (++meal.ticks < meal.interval) continue;
            meal.ticks = 0;
            entity.heal(1);
            if (--meal.health == 0) remaining.remove(i);
        }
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
