package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Common item registration. Feature packages own their item declarations.
 */
public final class ReduxItems {
    public static final Item BASS = food("bass", 2, 0.1F);
    public static final Item COOKED_BASS = food("cooked_bass", 6, 0.6F);
    public static final Item CATFISH = food("catfish", 2, 0.1F);
    public static final Item COOKED_CATFISH = food("cooked_catfish", 6, 0.6F);
    public static final Item LIZARD_TAIL = food("lizard_tail", 2, 0.1F);
    public static final Item COOKED_LIZARD_TAIL = food("cooked_lizard_tail", 5, 0.6F);
    public static final Item COOKED_EGG = food("cooked_egg", 4, 0.4F);
    public static final Item BASS_BUCKET = register("bass_bucket", new net.minecraft.world.item.MobBucketItem(
            ReduxEntities.BASS, net.minecraft.world.level.material.Fluids.WATER,
            net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1)));
    public static final Item CATFISH_BUCKET = register("catfish_bucket", new net.minecraft.world.item.MobBucketItem(
            ReduxEntities.CATFISH, net.minecraft.world.level.material.Fluids.WATER,
            net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1)));
    private ReduxItems() {
    }

    private static Item food(String name, int nutrition, float saturation) {
        return register(name, new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(nutrition).saturationModifier(saturation).build())));
    }

    public static <T extends Item> T register(String path, T item) {
        return Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(path), item);
    }
}
