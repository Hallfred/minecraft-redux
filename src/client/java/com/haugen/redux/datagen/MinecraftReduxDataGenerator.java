package com.haugen.redux.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import com.haugen.redux.datagen.ReduxWorldgenProvider;
import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import com.haugen.redux.worldgen.ReduxPlacedFeatures;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

public class MinecraftReduxDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
		pack.addProvider((net.fabricmc.fabric.api.datagen.v1.FabricDataOutput purgeOutput) -> new com.haugen.redux.datagen.ReduxContentPurgeProvider(purgeOutput));

		pack.addProvider(ReduxModelProvider::new);
		pack.addProvider(ReduxLanguageProvider::new);
		pack.addProvider(ReduxBlockTagProvider::new);
		pack.addProvider(ReduxItemTagProvider::new);
		pack.addProvider(ReduxLootTableProvider::new);
		pack.addProvider(ReduxRecipeProvider::new);
		pack.addProvider(ReduxWorldgenProvider::new);
	}

	@Override
	public void buildRegistry(RegistrySetBuilder registryBuilder) {
		registryBuilder.add(Registries.CONFIGURED_FEATURE, ReduxConfiguredFeatures::bootstrap);
		registryBuilder.add(Registries.PLACED_FEATURE, ReduxPlacedFeatures::bootstrap);
	}
}
