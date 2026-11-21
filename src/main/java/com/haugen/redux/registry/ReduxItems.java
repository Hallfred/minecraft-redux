package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.item.SwordItem;
import com.haugen.redux.item.TotemItem;
import com.haugen.redux.mixin.mobs.SpawnEggItemAccessor;
import com.mojang.datafixers.util.Pair;
import com.teamresourceful.resourcefullib.common.registry.ItemLikeResourcefulRegistry;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.*;

public final class ReduxItems {
    public static final Item BASS = food("bass", 2, 0.1F);
    public static final Item CATFISH = food("catfish", 2, 0.1F);
    public static final Item LIZARD_TAIL = food("lizard_tail", 2, 0.1F);
    public static final Item COOKED_LIZARD_TAIL = food("cooked_lizard_tail", 5, 0.6F);
    public static final Item COOKED_EGG = food("cooked_egg", 4, 0.4F);
    public static final Item BASS_BUCKET = register("bass_bucket", new net.minecraft.world.item.MobBucketItem(
            ReduxEntities.BASS, net.minecraft.world.level.material.Fluids.WATER,
            net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1)));
    public static final Item CATFISH_BUCKET = register("catfish_bucket", new net.minecraft.world.item.MobBucketItem(
            ReduxEntities.CATFISH, net.minecraft.world.level.material.Fluids.WATER,
            net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1)));
    public static final ItemLikeResourcefulRegistry<Item> ITEMS = new ItemLikeResourcefulRegistry<>(BuiltInRegistries.ITEM, MinecraftRedux.MOD_ID);
    // Fabric evaluates registration suppliers immediately; initialize this list first.
    private static final List<Pair<Supplier<? extends EntityType<? extends Mob>>, SpawnEggItem>> SPAWN_EGGS = new ArrayList<>();

    public final static RegistryEntry<Item> BARNACLE_SPAWN_EGG = registerSpawnEgg("barnacle_spawn_egg", ReduxEntities.BARNACLE, 0xFF56847E, 0xFF27514B);
    public final static RegistryEntry<Item> PENGUIN_SPAWN_EGG = registerSpawnEgg("penguin_spawn_egg", ReduxEntities.PENGUIN, 0xFF28272E, 0xFFDDB244);
    public final static RegistryEntry<Item> BARNACLE_TOOTH = registerItem("barnacle_tooth", Item::new, Item.Properties::new);
    public final static RegistryEntry<Item> PENGUIN_EGG = registerItem("penguin_egg", (properties) -> new BlockItem(ReduxBlocks.PENGUIN_EGG.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> PENGUIN_FEATHER = registerItem("penguin_feather", Item::new, Item.Properties::new);
    public final static RegistryEntry<Item> COPPER_GOLEM_SPAWN_EGG = registerSpawnEgg("copper_golem_spawn_egg", ReduxEntities.COPPER_GOLEM, 0xFF9A5038, 0xFFFC998);
    public final static RegistryEntry<Item> CRAB_SPAWN_EGG = registerSpawnEgg("crab_spawn_egg", ReduxEntities.CRAB, 0xFF333077, 0xFFFE984B);
    public final static RegistryEntry<Item> GLARE_SPAWN_EGG = registerSpawnEgg("glare_spawn_egg", ReduxEntities.GLARE, 0xFF70922D, 0xFF6A5227);
    public final static RegistryEntry<Item> ICEOLOGER_SPAWN_EGG = registerSpawnEgg("iceologer_spawn_egg", ReduxEntities.ICEOLOGER, 0xFF173873, 0xFF949B9B);
    public final static RegistryEntry<Item> ILLUSIONER_SPAWN_EGG = registerSpawnEgg("illusioner_spawn_egg", ReduxEntities.ILLUSIONER, 0xFF603E5C, 0xFF888E8E);
    public final static RegistryEntry<Item> MAULER_SPAWN_EGG = registerSpawnEgg("mauler_spawn_egg", ReduxEntities.MAULER, 0xFF534F25, 0xFF817B39);
    public final static RegistryEntry<Item> RASCAL_SPAWN_EGG = registerSpawnEgg("rascal_spawn_egg", ReduxEntities.RASCAL, 0xFF05736A, 0xFF8A521C);
    public final static RegistryEntry<Item> TUFF_GOLEM_SPAWN_EGG = registerSpawnEgg("tuff_golem_spawn_egg", ReduxEntities.TUFF_GOLEM, 0xFFA0A297, 0xFF5D5D52);
    public final static RegistryEntry<Item> WILDFIRE_SPAWN_EGG = registerSpawnEgg("wildfire_spawn_egg", ReduxEntities.WILDFIRE, 0xFF6C3100, 0xFFFFD528);
    public final static RegistryEntry<Item> END_ENDERMAN_SPAWN_EGG = registerSpawnEgg("end_enderman_spawn_egg", () -> ReduxEntities.END_ENDERMAN, 0xFF6C3100, 0xFFFFD528);
    public final static RegistryEntry<Item> CRAB_CLAW = registerItem("crab_claw", Item::new, Item.Properties::new);
    public final static RegistryEntry<Item> CRAB_EGG = registerItem("crab_egg", (properties) -> new BlockItem(ReduxBlocks.CRAB_EGG.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> COPPER_BUTTON = registerItem("copper_button", (properties) -> new BlockItem(ReduxBlocks.COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> EXPOSED_COPPER_BUTTON = registerItem("exposed_copper_button", (properties) -> new BlockItem(ReduxBlocks.EXPOSED_COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> WEATHERED_COPPER_BUTTON = registerItem("weathered_copper_button", (properties) -> new BlockItem(ReduxBlocks.WEATHERED_COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> OXIDIZED_COPPER_BUTTON = registerItem("oxidized_copper_button", (properties) -> new BlockItem(ReduxBlocks.OXIDIZED_COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> WAXED_COPPER_BUTTON = registerItem("waxed_copper_button", (properties) -> new BlockItem(ReduxBlocks.WAXED_COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> WAXED_EXPOSED_COPPER_BUTTON = registerItem("waxed_exposed_copper_button", (properties) -> new BlockItem(ReduxBlocks.WAXED_EXPOSED_COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> WAXED_WEATHERED_COPPER_BUTTON = registerItem("waxed_weathered_copper_button", (properties) -> new BlockItem(ReduxBlocks.WAXED_WEATHERED_COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> WAXED_OXIDIZED_COPPER_BUTTON = registerItem("waxed_oxidized_copper_button", (properties) -> new BlockItem(ReduxBlocks.WAXED_OXIDIZED_COPPER_BUTTON.get(), properties), () -> new Item.Properties().stacksTo(64));
    public final static RegistryEntry<Item> WILDFIRE_CROWN = registerItem("wildfire_crown", (properties) -> new ArmorItem(ReduxArmorMaterials.WILDFIRE.holder(), ArmorItem.Type.HELMET, properties), () -> new Item.Properties().stacksTo(1).fireResistant().durability(ArmorItem.Type.HELMET.getDurability(37)));
    public final static RegistryEntry<Item> WILDFIRE_CROWN_FRAGMENT = registerItem("wildfire_crown_fragment", Item::new, () -> new Item.Properties().fireResistant());
    public final static RegistryEntry<Item> TOTEM_OF_FREEZING = registerItem("totem_of_freezing", TotemItem::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public final static RegistryEntry<Item> TOTEM_OF_ILLUSION = registerItem("totem_of_illusion", TotemItem::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public final static RegistryEntry<Item> SILVER_SWORD = registerItem("silver_sword", SwordItem::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    private ReduxItems() {
    }

    private static Item food(String name, int nutrition, float saturation) {
        return register(name, new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(nutrition).saturationModifier(saturation).build())));
    }

    public static <T extends Item> T register(String path, T item) {
        return Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(path), item);
    }

    private static RegistryEntry<Item> registerItem(String id, Function<Item.Properties, Item> factory, Supplier<Item.Properties> getter) {

        return ITEMS.register(id, () -> factory.apply(getter.get()));

    }

    private static RegistryEntry<Item> registerSpawnEgg(
            String id,
            Supplier<? extends EntityType<? extends Mob>> typeIn,
            int primaryColorIn,
            int secondaryColorIn
    ) {
        return ITEMS.register(id, () -> {
            var spawnEgg = new SpawnEggItem(typeIn.get(), primaryColorIn, secondaryColorIn, new Item.Properties().stacksTo(64));

            SPAWN_EGGS.add(new Pair<>(typeIn, spawnEgg));

            return spawnEgg;
        });
    }

    public static void registerSpawnEggs() {
        var spawnEggMap = SpawnEggItemAccessor.friendsandfoes$getSpawnEggs();

        for (var entry : ReduxItems.SPAWN_EGGS) {
            spawnEggMap.put(entry.getFirst().get(), entry.getSecond());
        }
    }

    public static void registerAlligatorSpawnEgg() {
        var egg = Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("alligator_spawn_egg"),
                new SpawnEggItem(ReduxEntities.ALLIGATOR, 0x52613D, 0xB3A07A, new Item.Properties()));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS)
                .register(entries -> entries.accept(egg));
    }
}
