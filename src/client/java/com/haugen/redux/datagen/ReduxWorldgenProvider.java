package com.haugen.redux.datagen;

import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import java.util.concurrent.CompletableFuture;

public final class ReduxWorldgenProvider extends FabricDynamicRegistryProvider {
    public ReduxWorldgenProvider(FabricDataOutput output,
            CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        entries.add(ReduxConfiguredFeatures.PALM,
                registries.lookupOrThrow(Registries.CONFIGURED_FEATURE)
                        .getOrThrow(ReduxConfiguredFeatures.PALM).value());
    }

    @Override
    public String getName() { return "Minecraft Redux world generation"; }
}
