package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.block.PricklyPearBlock;
import com.haugen.redux.plant.ReduxPlants;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import net.minecraft.core.Direction;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.data.models.blockstates.PropertyDispatch;
import net.minecraft.data.models.blockstates.Variant;
import net.minecraft.data.models.blockstates.VariantProperties;
import net.minecraft.data.models.model.ModelTemplates;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;

public class ReduxModelProvider extends FabricModelProvider {
    public ReduxModelProvider(FabricDataOutput output) { super(output); }
    private static ResourceLocation model(String name) { return MinecraftRedux.id("block/" + name); }
    private static Variant variant(String name) { return Variant.variant().with(VariantProperties.MODEL, model(name)); }
    @Override public void generateBlockStateModels(BlockModelGenerators gen) {
        gen.woodProvider(ReduxBlocks.PALM_LOG).log(ReduxBlocks.PALM_LOG);
        gen.createTrivialCube(ReduxBlocks.PALM_PLANKS);
        gen.createTrivialCube(ReduxBlocks.PALM_LEAVES);
        gen.createCrossBlock(ReduxBlocks.PALM_SAPLING, BlockModelGenerators.TintState.NOT_TINTED);
        var coconut = PropertyDispatch.properties(CocoaBlock.FACING, CocoaBlock.AGE);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var rotation = switch (direction) {
                case EAST -> VariantProperties.Rotation.R90;
                case SOUTH -> VariantProperties.Rotation.R180;
                case WEST -> VariantProperties.Rotation.R270;
                default -> VariantProperties.Rotation.R0;
            };
            for (int age = 0; age < 3; age++) coconut.select(direction, age,
                    variant("coconut_age" + age).with(VariantProperties.Y_ROT, rotation));
        }
        gen.blockStateOutput.accept(MultiVariantGenerator.multiVariant(ReduxBlocks.COCONUT_CROP).with(coconut));
        gen.skipAutoItemBlock(ReduxBlocks.COCONUT_CROP);
        simple(gen, ReduxPlants.GOLDEN_GRASS, "golden_grass");
        simple(gen, ReduxPlants.TUMBLEWEED, "tumbleweed");
        cactus(gen, ReduxPlants.PRICKLY_PEAR, "prickly_pear");
        cactus(gen, ReduxPlants.FLOWERING_CACTUS, "flowering_cactus");
        var grapes = PropertyDispatch.property(CropBlock.AGE);
        for (int age = 0; age < 8; age++) grapes.select(age, variant("grapevine_age" + age));
        gen.blockStateOutput.accept(MultiVariantGenerator.multiVariant(ReduxPlants.GRAPEVINE).with(grapes));
        gen.skipAutoItemBlock(ReduxPlants.GRAPEVINE);
    }
    private static void simple(BlockModelGenerators gen, Block block, String name) {
        gen.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, model(name)));
        gen.delegateItemModel(block, model(name));
    }
    private static void cactus(BlockModelGenerators gen, Block block, String name) {
        var states = PropertyDispatch.properties(PricklyPearBlock.AGE, PricklyPearBlock.VARIANT);
        for (int age = 0; age < 4; age++) for (int type = 0; type < 2; type++)
            states.select(age, type, variant(name + "_" + type + "_age" + age));
        gen.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(states));
        gen.delegateItemModel(block, model(name + "_0_age3"));
    }
    @Override public void generateItemModels(ItemModelGenerators gen) {
        gen.generateFlatItem(ReduxBlocks.COCONUT_CROP.asItem(), ModelTemplates.FLAT_ITEM);
    }
}
