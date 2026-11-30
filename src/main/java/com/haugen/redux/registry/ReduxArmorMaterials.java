package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.teamresourceful.resourcefullib.common.registry.HolderRegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

public final class ReduxArmorMaterials {
    public static final ResourcefulRegistry<ArmorMaterial> ARMOR_MATERIALS = ResourcefulRegistries.create(BuiltInRegistries.ARMOR_MATERIAL, MinecraftRedux.MOD_ID);

    public final static HolderRegistryEntry<ArmorMaterial> WILDFIRE = ARMOR_MATERIALS.registerHolder("wildfire_crown", () -> createArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), enumMap -> {
                enumMap.put(ArmorItem.Type.BOOTS, 3);
                enumMap.put(ArmorItem.Type.LEGGINGS, 6);
                enumMap.put(ArmorItem.Type.CHESTPLATE, 8);
                enumMap.put(ArmorItem.Type.HELMET, 3);
                enumMap.put(ArmorItem.Type.BODY, 11);
            }),
            ReduxSoundEvents.ITEM_EQUIP_WILDFIRE_CROWN.holder(),
            () -> Ingredient.of(ReduxTags.ItemTags.REPAIRS_WILDFIRE_CROWN))
    );

    public static final HolderRegistryEntry<ArmorMaterial> TITANIUM = ARMOR_MATERIALS.registerHolder("titanium", () ->
            new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), enumMap -> {
                enumMap.put(ArmorItem.Type.BOOTS, 3);
                enumMap.put(ArmorItem.Type.LEGGINGS, 6);
                enumMap.put(ArmorItem.Type.CHESTPLATE, 8);
                enumMap.put(ArmorItem.Type.HELMET, 3);
                enumMap.put(ArmorItem.Type.BODY, 0);
            }), 15, SoundEvents.ARMOR_EQUIP_DIAMOND,
                    () -> Ingredient.of(com.haugen.redux.content.titanium.TitaniumContent.INGOT),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("diamond"))), 2.0F, 0.0F));

    private ReduxArmorMaterials() {
    }

    private static ArmorMaterial createArmorMaterial(
            EnumMap<ArmorItem.Type, Integer> enumMap,
            Holder<SoundEvent> equipSound,
            Supplier<Ingredient> repairIngredient
    ) {
        EnumMap<ArmorItem.Type, Integer> defenseMap = new EnumMap<>(ArmorItem.Type.class);

        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            defenseMap.put(type, enumMap.get(type));
        }

        List<ArmorMaterial.Layer> layers = List.of(new ArmorMaterial.Layer(MinecraftRedux.id("wildfire_crown")));

        return new ArmorMaterial(defenseMap, 9, equipSound, repairIngredient, layers, (float) 1.0, (float) 0.0);
    }
}

