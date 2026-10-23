package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public class ReduxConfiguredFeatures {

    public static final ResourceKey<ConfiguredFeature<?, ?>> CYPRESS_TREE = registerKey("cypress_tree");
    public static final ResourceKey<ConfiguredFeature<?, ?>> OLIVE_TREE = registerKey("olive_tree");

    public static ResourceKey<ConfiguredFeature<?, ?>> registerKey(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, name));
    }
}


