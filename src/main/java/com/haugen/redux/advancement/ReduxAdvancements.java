package com.haugen.redux.advancement;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ReduxAdvancements {
    private ReduxAdvancements() {}

    public static void award(ServerPlayer player, String path) {
        var advancement = player.server.getAdvancements().get(MinecraftRedux.id("redux/" + path));
        if (advancement != null) player.getAdvancements().award(advancement, "completed");
    }

    public static void smelted(ServerPlayer player, ItemStack stack) {
        if (stack.is(Items.COPPER_INGOT)) award(player, "under_pressure");
        if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(MinecraftRedux.id("steel_ingot"))) award(player, "steel_yourself");
        if (isCookedFish(stack)) award(player, "delicious_fish");
    }

    public static boolean isCookedFish(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return stack.is(Items.COOKED_COD) || stack.is(Items.COOKED_SALMON)
                || id.equals(MinecraftRedux.id("cooked_fish")) || id.equals(MinecraftRedux.id("cooked_large_fish"));
    }
}
