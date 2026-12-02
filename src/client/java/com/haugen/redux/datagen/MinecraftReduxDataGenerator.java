package com.haugen.redux.datagen;

import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import com.haugen.redux.worldgen.ReduxPlacedFeatures;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

public class MinecraftReduxDataGenerator implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
        pack.addProvider(ReduxDataProvider::new);
    }

    @Override
    public void buildRegistry(RegistrySetBuilder registryBuilder) {
        registryBuilder.add(Registries.CONFIGURED_CARVER, context -> AuthoredWorldgenBootstrap.load(context,
                Registries.CONFIGURED_CARVER, net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver.DIRECT_CODEC,
                "configured_carver", java.util.Set.of()));
        registryBuilder.add(Registries.PROCESSOR_LIST, context -> AuthoredWorldgenBootstrap.load(context,
                Registries.PROCESSOR_LIST, net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType.DIRECT_CODEC,
                "processor_list", java.util.Set.of()));
        registryBuilder.add(Registries.CONFIGURED_FEATURE, context -> {
            ReduxConfiguredFeatures.bootstrap(context);
            AuthoredWorldgenBootstrap.load(context, Registries.CONFIGURED_FEATURE,
                    net.minecraft.world.level.levelgen.feature.ConfiguredFeature.DIRECT_CODEC, "configured_feature",
                    ReduxConfiguredFeatures.ALL.stream().map(net.minecraft.resources.ResourceKey::location).collect(java.util.stream.Collectors.toSet()));
        });
        registryBuilder.add(Registries.PLACED_FEATURE, context -> {
            ReduxPlacedFeatures.bootstrap(context);
            var generated = new java.util.HashSet<net.minecraft.resources.ResourceLocation>();
            com.haugen.redux.worldgen.plant.ReduxPlantFeatures.ALL_PLACED.forEach(key -> generated.add(key.location()));
            generated.add(ReduxPlacedFeatures.JUNGLE_NEAR_WATER.location());
            AuthoredWorldgenBootstrap.load(context, Registries.PLACED_FEATURE,
                    net.minecraft.world.level.levelgen.placement.PlacedFeature.DIRECT_CODEC, "placed_feature", generated);
        });
        registryBuilder.add(Registries.BIOME, context -> AuthoredWorldgenBootstrap.load(context, Registries.BIOME,
                net.minecraft.world.level.biome.Biome.DIRECT_CODEC, "biome", java.util.Set.of()));
    }
}
