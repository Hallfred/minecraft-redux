package com.haugen.redux.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

public class MinecraftReduxDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();

		pack.addProvider(ReduxModelProvider::new);
		pack.addProvider(ReduxLanguageProvider::new);
		pack.addProvider(ReduxBlockTagProvider::new);
		pack.addProvider(ReduxItemTagProvider::new);
		pack.addProvider(ReduxLootTableProvider::new);
		pack.addProvider(ReduxRecipeProvider::new);
	}
}
