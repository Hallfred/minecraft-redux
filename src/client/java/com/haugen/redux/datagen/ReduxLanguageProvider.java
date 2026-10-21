package com.haugen.redux.datagen;

import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class ReduxLanguageProvider extends FabricLanguageProvider {
    // For newer Fabric versions, add HolderLookup.Provider to the constructor
    public ReduxLanguageProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
        translationBuilder.add(ReduxBlocks.COCONUT_CROP, "Coconut");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.GOLDEN_GRASS, "Golden Grass");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.TUMBLEWEED, "Tumbleweed");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.PRICKLY_PEAR, "Prickly Pear Cactus");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.FLOWERING_CACTUS, "Flowering Cactus");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.GRAPEVINE, "Grapevine");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.GRAPES, "Grapes");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.GRAPE_SEEDS, "Grape Seeds");
        translationBuilder.add(com.haugen.redux.plant.ReduxPlants.PRICKLY_PEAR_FRUIT, "Prickly Pear");
        translationBuilder.add(ReduxBlocks.PALM_PLANKS, "Palm Planks");
        translationBuilder.add(ReduxBlocks.PALM_LOG, "Palm Log");
        translationBuilder.add(ReduxBlocks.PALM_LEAVES, "Palm Leaves");
        translationBuilder.add(ReduxBlocks.PALM_SAPLING, "Palm Sapling");
    }
}
