package com.haugen.redux.nautilus;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.ReduxEntities;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.biome.Biomes;
import java.util.Optional;
import java.util.function.Supplier;

/** Nautilus-only content, kept independent of VanillaBackport's platform library. */
public final class NautilusContent {
    public static final TagKey<net.minecraft.world.level.biome.Biome> CORAL_ZOMBIE_NAUTILUS_BIOMES =
            TagKey.create(Registries.BIOME, MinecraftRedux.id("spawns_coral_variant_zombie_nautilus"));
    public static final Item ZOMBIE_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("zombie_nautilus_spawn_egg"),
            new SpawnEggItem(ReduxEntities.ZOMBIE_NAUTILUS, 14277311, 3622707, new Item.Properties()));
    public static final TagKey<Item> NAUTILUS_FOOD = itemTag("nautilus_food");
    public static final TagKey<Item> NAUTILUS_BUCKET_FOOD = itemTag("nautilus_bucket_food");
    public static final TagKey<Item> NAUTILUS_TAMING_ITEMS = itemTag("nautilus_taming_items");
    public static final TagKey<EntityType<?>> NAUTILUS_HOSTILES = TagKey.create(Registries.ENTITY_TYPE, MinecraftRedux.id("nautilus_hostiles"));
    public static final Supplier<MemoryModuleType<Integer>> CHARGE_COOLDOWN_TICKS = memory("nautilus_charge_cooldown");
    public static final Supplier<MemoryModuleType<Integer>> ATTACK_TARGET_COOLDOWN = memory("nautilus_attack_cooldown");
    public static final Supplier<SensorType<TemptingSensor>> NAUTILUS_TEMPTATIONS = sensor();
    public static final Holder<MobEffect> BREATH_OF_THE_NAUTILUS = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT, MinecraftRedux.id("breath_of_the_nautilus"),
            new MobEffect(MobEffectCategory.BENEFICIAL, 65518) {});
    public static final MenuType<NautilusInventoryMenu> MENU = Registry.register(BuiltInRegistries.MENU,
            MinecraftRedux.id("nautilus"), new ExtendedScreenHandlerType<>((id, inventory, entityId) -> {
                if (!(inventory.player.level().getEntity(entityId) instanceof AbstractNautilus nautilus)) {
                    throw new IllegalStateException("Missing Nautilus for inventory " + entityId);
                }
                return new NautilusInventoryMenu(id, inventory, new SimpleContainer(1), nautilus);
            }, ByteBufCodecs.VAR_INT));
    public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("nautilus_spawn_egg"),
            new SpawnEggItem(ReduxEntities.NAUTILUS, 0xD6BBA0, 0xA35336, new Item.Properties()));
    public static final Item IRON_ARMOR = armor("iron", ArmorMaterials.IRON);
    public static final Holder<ArmorMaterial> COPPER_MATERIAL = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,
            MinecraftRedux.id("copper"), new ArmorMaterial(java.util.Map.of(ArmorItem.Type.BODY, 4), 8,
                    net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON,
                    () -> net.minecraft.world.item.crafting.Ingredient.of(Items.COPPER_INGOT),
                    java.util.List.of(new ArmorMaterial.Layer(MinecraftRedux.id("copper"))), 0.0F, 0.0F));
    public static final Item COPPER_ARMOR = armor("copper", COPPER_MATERIAL);
    public static final Item GOLDEN_ARMOR = armor("golden", ArmorMaterials.GOLD);
    public static final Item DIAMOND_ARMOR = armor("diamond", ArmorMaterials.DIAMOND);
    public static final Item NETHERITE_ARMOR = armor("netherite", ArmorMaterials.NETHERITE);

    public static final Supplier<SoundEvent> NAUTILUS_AMBIENT = sound("entity.nautilus.ambient");
    public static final Supplier<SoundEvent> NAUTILUS_AMBIENT_ON_LAND = sound("entity.nautilus.ambient_land");
    public static final Supplier<SoundEvent> NAUTILUS_DASH = sound("entity.nautilus.dash");
    public static final Supplier<SoundEvent> NAUTILUS_DASH_ON_LAND = sound("entity.nautilus.dash_land");
    public static final Supplier<SoundEvent> NAUTILUS_DASH_READY = sound("entity.nautilus.dash_ready");
    public static final Supplier<SoundEvent> NAUTILUS_DASH_READY_ON_LAND = sound("entity.nautilus.dash_ready_land");
    public static final Supplier<SoundEvent> NAUTILUS_DEATH = sound("entity.nautilus.death");
    public static final Supplier<SoundEvent> NAUTILUS_DEATH_ON_LAND = sound("entity.nautilus.death_land");
    public static final Supplier<SoundEvent> NAUTILUS_EAT = sound("entity.nautilus.eat");
    public static final Supplier<SoundEvent> NAUTILUS_HURT = sound("entity.nautilus.hurt");
    public static final Supplier<SoundEvent> NAUTILUS_HURT_ON_LAND = sound("entity.nautilus.hurt_land");
    public static final Supplier<SoundEvent> NAUTILUS_SWIM = sound("entity.nautilus.swim");
    public static final Supplier<SoundEvent> NAUTILUS_RIDING = sound("entity.nautilus.riding");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_AMBIENT = sound("entity.baby_nautilus.ambient");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_AMBIENT_ON_LAND = sound("entity.baby_nautilus.ambient_land");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_DEATH = sound("entity.baby_nautilus.death");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_DEATH_ON_LAND = sound("entity.baby_nautilus.death_land");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_EAT = sound("entity.baby_nautilus.eat");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_HURT = sound("entity.baby_nautilus.hurt");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_HURT_ON_LAND = sound("entity.baby_nautilus.hurt_land");
    public static final Supplier<SoundEvent> BABY_NAUTILUS_SWIM = sound("entity.baby_nautilus.swim");
    public static final Supplier<SoundEvent> NAUTILUS_SADDLE_UNDERWATER_EQUIP = sound("item.nautilus_saddle_underwater_equip");
    public static final Supplier<SoundEvent> NAUTILUS_SADDLE_EQUIP = sound("item.nautilus_saddle_equip");
    public static final Supplier<SoundEvent> ARMOR_EQUIP_NAUTILUS = sound("item.armor.equip_nautilus");
    public static final Supplier<SoundEvent> ARMOR_UNEQUIP_NAUTILUS = sound("item.armor.unequip_nautilus");

    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_AMBIENT = sound("entity.zombie_nautilus.ambient");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_AMBIENT_ON_LAND = sound("entity.zombie_nautilus.ambient_land");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_DASH = sound("entity.zombie_nautilus.dash");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_DASH_ON_LAND = sound("entity.zombie_nautilus.dash_land");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_DASH_READY = sound("entity.zombie_nautilus.dash_ready");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_DASH_READY_ON_LAND = sound("entity.zombie_nautilus.dash_ready_land");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_DEATH = sound("entity.zombie_nautilus.death");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_DEATH_ON_LAND = sound("entity.zombie_nautilus.death_land");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_EAT = sound("entity.zombie_nautilus.eat");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_HURT = sound("entity.zombie_nautilus.hurt");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_HURT_ON_LAND = sound("entity.zombie_nautilus.hurt_land");
    public static final Supplier<SoundEvent> ZOMBIE_NAUTILUS_SWIM = sound("entity.zombie_nautilus.swim");

    private NautilusContent() {}

    private static TagKey<Item> itemTag(String name) {
        return TagKey.create(Registries.ITEM, MinecraftRedux.id(name));
    }

    private static Supplier<MemoryModuleType<Integer>> memory(String name) {
        MemoryModuleType<Integer> value = Registry.register(BuiltInRegistries.MEMORY_MODULE_TYPE,
                MinecraftRedux.id(name), new MemoryModuleType<>(Optional.of(Codec.INT)));
        return () -> value;
    }

    private static Supplier<SensorType<TemptingSensor>> sensor() {
        SensorType<TemptingSensor> value = Registry.register(BuiltInRegistries.SENSOR_TYPE,
                MinecraftRedux.id("nautilus_temptations"), new SensorType<>(() -> new TemptingSensor(NautilusAi.getTemptations())));
        return () -> value;
    }

    private static Item armor(String name, Holder<ArmorMaterial> material) {
        Item.Properties properties = new Item.Properties().stacksTo(1);
        if (name.equals("netherite")) properties.fireResistant();
        return Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(name + "_nautilus_armor"), new NautilusArmorItem(material, properties));
    }

    private static Supplier<SoundEvent> sound(String name) {
        SoundEvent sound = Registry.register(BuiltInRegistries.SOUND_EVENT, MinecraftRedux.id(name), SoundEvent.createVariableRangeEvent(MinecraftRedux.id(name)));
        return () -> sound;
    }

    public static void register() {
        NautilusLoot.register();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
            entries.accept(SPAWN_EGG);
            entries.accept(ZOMBIE_SPAWN_EGG);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(COPPER_ARMOR); entries.accept(IRON_ARMOR); entries.accept(GOLDEN_ARMOR); entries.accept(DIAMOND_ARMOR); entries.accept(NETHERITE_ARMOR);
        });
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.LUKEWARM_OCEAN,
                Biomes.DEEP_LUKEWARM_OCEAN, Biomes.WARM_OCEAN), MobCategory.WATER_CREATURE, ReduxEntities.NAUTILUS, 5, 1, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN,
                Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN), MobCategory.WATER_CREATURE, ReduxEntities.NAUTILUS, 10, 1, 3);
    }
}
