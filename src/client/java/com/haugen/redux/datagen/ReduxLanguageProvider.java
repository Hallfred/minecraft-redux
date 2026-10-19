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
        translationBuilder.add(ReduxBlocks.PALM_PLANKS, "Palm Planks");
        translationBuilder.add(ReduxBlocks.PALM_LOG, "Palm Log");
        translationBuilder.add(ReduxBlocks.PALM_LEAVES, "Palm Leaves");
        translationBuilder.add(ReduxBlocks.PALM_SAPLING, "Palm Sapling");
    }
}
