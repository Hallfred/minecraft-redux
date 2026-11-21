// SPDX-License-Identifier: CC-BY-NC-SA-4.0
package com.haugen.redux.content.food;

import com.haugen.redux.MinecraftRedux;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class FishingContent {
    private static final Map<Item, Integer> RARITIES = new IdentityHashMap<>();
    private static final List<SoundEvent> SOUNDS = new ArrayList<>();

    public static void register() {
        for (var fish : FoodCatalog.fishes()) {
            RARITIES.put(BuiltInRegistries.ITEM.getOptional(fish.item()).orElseThrow(() ->
                    new IllegalStateException("Unregistered fishing catch: " + fish.item())), fish.rarity());
        }
        for (int i = 1; i <= 4; i++) {
            var id = MinecraftRedux.id("fishing." + i + "_star");
            SOUNDS.add(Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static void caught(Player player, List<ItemStack> stacks) {
        int rarity = stacks.stream().mapToInt(stack -> RARITIES.getOrDefault(stack.getItem(), 0)).max().orElse(0);
        if (rarity > 0 && player instanceof ServerPlayer serverPlayer)
            serverPlayer.playNotifySound(SOUNDS.get(rarity - 1), SoundSource.RECORDS, 1, 1);
    }

    private FishingContent() {}
}
