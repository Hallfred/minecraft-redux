// SPDX-License-Identifier: CC-BY-NC-SA-4.0
package com.haugen.redux.content.food;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import java.util.*;

public final class FishingContent {
    private static final Map<Item, Integer> RARITIES = new IdentityHashMap<>();
    private static final List<SoundEvent> SOUNDS = new ArrayList<>();
    public static Item almanac;

    public static void register() {
        for (var element : FoodCatalog.DATA.getAsJsonArray("fishes")) {
            var fish = element.getAsJsonObject();
            RARITIES.put(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(fish.get("id").getAsString())), fish.get("rarity").getAsInt());
        }
        for (int i = 1; i <= 4; i++) {
            var id = MinecraftRedux.id("fishing." + i + "_star");
            SOUNDS.add(Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
        }
        var pages = new ArrayList<Filterable<Component>>();
        pages.add(Filterable.passThrough(Component.literal("Angler's Almanac\n\nFish vary by climate and water type. Stars show rarity.\n\nLuck improves treasure odds; treasure needs open water.\n\nCook fish before eating, especially pufferfish.")));
        for (var entry : FoodCatalog.DATA.getAsJsonObject("resources").entrySet()) {
            String path = entry.getKey();
            String prefix = "data/minecraft-redux/loot_table/fishing/";
            if (!path.startsWith(prefix) || path.substring(prefix.length()).contains("/")) continue;
            String region = path.substring(prefix.length()).replace(".json", "").replace('_', ' ');
            var page = Component.literal(region.toUpperCase(Locale.ROOT) + "\n\n");
            for (var element : entry.getValue().getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries")) {
                var fish = element.getAsJsonObject();
                if (fish.has("value")) {
                    String name = fish.get("value").getAsString().replaceFirst(".*fish/", "");
                    var item = name.equals("axolotl") ? Items.AXOLOTL_BUCKET : BuiltInRegistries.ITEM.get(MinecraftRedux.id(name));
                    if (item == Items.AIR) item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(name));
                    page.append(item.getName(new ItemStack(item))).append(" " + "★".repeat(RARITIES.getOrDefault(item, 1)) + "\n");
                } else if (fish.has("name")) page.append(Component.translatable("item." + fish.get("name").getAsString().replace(':', '.'))).append("\n");
            }
            pages.add(Filterable.passThrough(page));
        }
        var content = new WrittenBookContent(Filterable.passThrough("Angler's Almanac"), "Minecraft Redux", 0, pages, true);
        almanac = ReduxItems.register("anglers_almanac", new WrittenBookItem(new Item.Properties().stacksTo(1).component(DataComponents.WRITTEN_BOOK_CONTENT, content)) {
            @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                if (player instanceof ServerPlayer serverPlayer) serverPlayer.connection.send(new ClientboundOpenBookPacket(hand));
                return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
            }
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(almanac));
    }

    public static void caught(Player player, List<ItemStack> stacks) {
        int rarity = stacks.stream().mapToInt(stack -> RARITIES.getOrDefault(stack.getItem(), 0)).max().orElse(0);
        if (rarity > 0 && player instanceof ServerPlayer serverPlayer)
            serverPlayer.playNotifySound(SOUNDS.get(rarity - 1), SoundSource.RECORDS, 1, 1);
    }

    private FishingContent() {}
}
