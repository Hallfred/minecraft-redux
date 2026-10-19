package com.haugen.redux.datagen; // Matches your client folder

import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;

public class ReduxModelProvider extends FabricModelProvider {
    public ReduxModelProvider(FabricDataOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators blockStateModelGenerator) {
        blockStateModelGenerator.woodProvider(ReduxBlocks.PALM_LOG).log(ReduxBlocks.PALM_LOG);
        blockStateModelGenerator.createTrivialCube(ReduxBlocks.PALM_PLANKS);

        // Generates standard full-cube blockstate & model optimized for transparency layers
        blockStateModelGenerator.createTrivialCube(ReduxBlocks.PALM_LEAVES);

        // Generates a cross/flat model blockstate (like flowers/saplings)
        // and configures its corresponding handheld item model style.
        blockStateModelGenerator.createCrossBlock(ReduxBlocks.PALM_SAPLING, BlockModelGenerators.TintState.NOT_TINTED);
    }


    @Override
    public void generateItemModels(ItemModelGenerators itemModelGenerator) {
        // Left blank for now
    }
}
