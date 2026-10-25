package com.haugen.redux.content.ocean;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxEntities;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Supplier;

public final class OceanCreeperContent {
    public static final Supplier<SoundEvent> OCEAN_DEATH = sound("death");
    public static final Supplier<SoundEvent> OCEAN_HURT_DEFLATED = sound("hurt");
    public static final Supplier<SoundEvent> OCEAN_HURT_INFLATED = sound("hurt_inflated");
    public static final Supplier<SoundEvent> OCEAN_INFLATE = sound("inflate");
    public static final Supplier<SoundEvent> OCEAN_DEFLATE = sound("deflate");

    private OceanCreeperContent() {
    }

    private static Supplier<SoundEvent> sound(String name) {
        var id = MinecraftRedux.id("entity.ocean_creeper." + name);
        SoundEvent sound = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        return () -> sound;
    }

    public static void register() {
        Item spawnEgg = Items.SPAWN_EGG;
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS)
                .register(entries -> entries.accept(spawnEgg));
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN),
                MobCategory.MONSTER, ReduxEntities.OCEAN_CREEPER, 10, 1, 2);
    }

    private static final class Items {
        private static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM,
                MinecraftRedux.id("ocean_creeper_spawn_egg"),
                new SpawnEggItem(ReduxEntities.OCEAN_CREEPER, 0x387B79, 0xB19B72, new Item.Properties()));
    }
}
