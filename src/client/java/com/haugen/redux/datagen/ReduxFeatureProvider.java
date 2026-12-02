package com.haugen.redux.datagen;

import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import com.haugen.redux.worldgen.ReduxPlacedFeatures;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;

import java.util.concurrent.CompletableFuture;

public final class ReduxFeatureProvider extends FabricDynamicRegistryProvider {
    public ReduxFeatureProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(output, future);
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        var lookup = registries.lookupOrThrow(Registries.CONFIGURED_FEATURE);
        for (var key : ReduxConfiguredFeatures.ALL) entries.add(key, lookup.getOrThrow(key).value());
        var placed = registries.lookupOrThrow(Registries.PLACED_FEATURE);
        for (var key : com.haugen.redux.worldgen.plant.ReduxPlantFeatures.ALL_PLACED)
            entries.add(key, placed.getOrThrow(key).value());
        entries.add(ReduxPlacedFeatures.JUNGLE_NEAR_WATER,
                placed.getOrThrow(ReduxPlacedFeatures.JUNGLE_NEAR_WATER).value());
    }

    @Override
    public String getName() {
        return "Minecraft Redux configured and placed features";
    }
}
