package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import java.util.List;

public final class ReduxConfiguredFeatures {
    public static final List<ResourceKey<ConfiguredFeature<?, ?>>> ALL = List.of(
            com.haugen.redux.worldgen.plant.ReduxPlantFeatures.GOLDEN);

    private ReduxConfiguredFeatures() {
    }

    public static ResourceKey<ConfiguredFeature<?, ?>> key(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, MinecraftRedux.id(name));
    }

    public static void bootstrap(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        com.haugen.redux.worldgen.plant.ReduxPlantFeatures.bootstrapConfigured(context);
    }
}
