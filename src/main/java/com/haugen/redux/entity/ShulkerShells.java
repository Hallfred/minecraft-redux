package com.haugen.redux.entity;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.mixin.mobs.ShulkerColorAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.Shulker;
import org.jetbrains.annotations.Nullable;

public final class ShulkerShells {
    // Vanilla uses 0–15 for dyes and 16 for the undyed shell.
    private static final int FIRST_EXTRA_COLOR = 17;
    private static final ResourceLocation[] TEXTURES = {
            texture("amber"), texture("aqua"), texture("indigo"), texture("maroon")
    };

    private ShulkerShells() {
    }

    private static ResourceLocation texture(String color) {
        return MinecraftRedux.id("textures/entity/shulker/shulker_" + color + ".png");
    }

    @Nullable
    public static ResourceLocation texture(Shulker shulker) {
        int index = color(shulker) - FIRST_EXTRA_COLOR;
        return index >= 0 && index < TEXTURES.length ? TEXTURES[index] : null;
    }

    public static void choose(Shulker shulker, RandomSource random) {
        if (color(shulker) == FIRST_EXTRA_COLOR - 1 && random.nextInt(4) == 0) {
            setColor(shulker, (byte) (FIRST_EXTRA_COLOR + random.nextInt(TEXTURES.length)));
        }
    }

    public static void inherit(Shulker parent, Shulker offspring) {
        setColor(offspring, color(parent));
    }

    private static byte color(Shulker shulker) {
        return shulker.getEntityData().get(ShulkerColorAccessor.redux$colorId());
    }

    private static void setColor(Shulker shulker, byte color) {
        shulker.getEntityData().set(ShulkerColorAccessor.redux$colorId(), color);
    }
}
