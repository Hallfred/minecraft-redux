package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.plant.ReduxPlants;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.TreeContent;
import com.haugen.redux.content.wood.WoodContent;
import java.util.List;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.data.models.blockstates.PropertyDispatch;
import net.minecraft.data.models.blockstates.Variant;
import net.minecraft.data.models.blockstates.VariantProperties;
import net.minecraft.data.models.model.ModelLocationUtils;
import net.minecraft.data.models.model.ModelTemplates;
import net.minecraft.data.models.model.TextureMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CropBlock;

public class ReduxModelProvider extends FabricModelProvider {
    public ReduxModelProvider(FabricDataOutput output) {
        super(output);
    }

    private static ResourceLocation model(String name) {
        return MinecraftRedux.id("block/" + name);
    }

    private static Variant variant(String name) {
        return Variant.variant().with(VariantProperties.MODEL, model(name));
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators gen) {
        for (var block : List.of(com.haugen.redux.content.biome.ThemedBlocks.YELLOW_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.RED_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.MARL,
                com.haugen.redux.content.biome.ThemedBlocks.DRY_CLAY,
                com.haugen.redux.content.biome.ThemedBlocks.HARDENED_DIRT,
                com.haugen.redux.content.biome.ThemedBlocks.SMOOTH_BASALT_IRON_ORE)) gen.createTrivialCube(block);
        for (var block : List.of(com.haugen.redux.content.biome.ThemedBlocks.YELLOW_SHRUB,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_SHRUB,
                com.haugen.redux.content.biome.ThemedBlocks.DESERT_LILY,
                com.haugen.redux.content.biome.ThemedBlocks.STUNTED_RED_SHRUB))
            gen.createCrossBlock(block, BlockModelGenerators.TintState.NOT_TINTED);
        var materials = new BlockModelGenerators(gen.blockStateOutput,
                (id, model) -> gen.modelOutput.accept(id, () -> MaterialTextures.model(model.get())),
                item -> gen.skipAutoItemBlock(net.minecraft.world.level.block.Block.byItem(item)));
        for (var set : WoodContent.sets()) {
            materials.woodProvider(set.log()).log(set.log());
            materials.family(set.planks()).generateFor(MaterialFamilies.wood(set));
        }
        for (var set : StoneContent.sets()) materials.family(set.base()).generateFor(MaterialFamilies.stone(set));
        var column = net.minecraft.data.models.model.TexturedModel.createDefault(block -> TextureMapping.column(
                TextureMapping.getBlockTexture(block), TextureMapping.getBlockTexture(block, "_top")), ModelTemplates.CUBE_COLUMN);
        materials.createAxisAlignedPillarBlock(StoneContent.MARBLE_PILLAR, column);
        materials.createAxisAlignedPillarBlock(StoneContent.MARBLE_CAPSTONE, column);
        materials.createTrivialCube(StoneContent.CARVED_LIMESTONE);
        for (var set : WoodContent.sets()) {
            if (set.tree().assets != TreeContent.Assets.SIMPLE) continue;
            materials.createTrivialCube(set.tree().leaves);
            materials.createCrossBlock(set.tree().sapling, BlockModelGenerators.TintState.NOT_TINTED);
        }
        gen.createCrossBlock(ReduxPlants.GOLDEN_GRASS, BlockModelGenerators.TintState.NOT_TINTED);
        gen.skipAutoItemBlock(ReduxPlants.GOLDEN_GRASS);
        gen.createCrossBlockWithDefaultItem(ReduxPlants.SHORT_GOLDEN_GRASS, BlockModelGenerators.TintState.NOT_TINTED);
        new BlockModelGenerators(gen.blockStateOutput, gen.modelOutput,
                item -> gen.skipAutoItemBlock(net.minecraft.world.level.block.Block.byItem(item))) {
            @Override public void createSimpleFlatItemModel(net.minecraft.world.item.Item item) {
                createSimpleFlatItemModel(net.minecraft.world.level.block.Block.byItem(item));
            }
        }.createFlowerBed(ReduxPlants.AZALEA_FLOWERS);
        var grapes = PropertyDispatch.property(CropBlock.AGE);
        for (int age = 0; age < 8; age++) grapes.select(age, variant("grapevine_age" + age));
        gen.blockStateOutput.accept(MultiVariantGenerator.multiVariant(ReduxPlants.GRAPEVINE).with(grapes));
        gen.skipAutoItemBlock(ReduxPlants.GRAPEVINE);
    }

    @Override
    public void generateItemModels(ItemModelGenerators gen) {
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(com.haugen.redux.content.steel.SteelContent.MATTOCK),
                TextureMapping.layer0(MinecraftRedux.id("item/steel/steel_mattock")), gen.output);
        compoundBowModels(gen);
        for (var item : List.of(com.haugen.redux.content.steel.SteelContent.INGOT,
                com.haugen.redux.content.steel.SteelContent.NUGGET,
                com.haugen.redux.content.steel.SteelContent.SHEARS)) {
            String name = item == Items.SHEARS ? "steel_shears"
                    : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
            ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(item),
                    TextureMapping.layer0(MinecraftRedux.id("item/steel/" + name)), gen.output);
        }
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxPlants.GOLDEN_GRASS.asItem()),
                TextureMapping.layer0(MinecraftRedux.id("block/golden_grass")), gen.output);
    }

    private static void compoundBowModels(ItemModelGenerators gen) {
        var base = new com.google.gson.JsonObject();
        base.addProperty("parent", "minecraft:item/bow");
        var textures = new com.google.gson.JsonObject();
        textures.addProperty("layer0", "minecraft-redux:item/steel/compound_bow");
        base.add("textures", textures);
        var overrides = new com.google.gson.JsonArray();
        for (int stage = 0; stage < 3; stage++) {
            String name = "compound_bow_pulling_" + stage;
            var pulling = new com.google.gson.JsonObject();
            pulling.addProperty("parent", "minecraft:item/bow");
            var layer = new com.google.gson.JsonObject();
            layer.addProperty("layer0", "minecraft-redux:item/steel/" + name);
            pulling.add("textures", layer);
            gen.output.accept(MinecraftRedux.id("item/" + name), () -> pulling);
            var predicate = new com.google.gson.JsonObject();
            predicate.addProperty("pulling", 1);
            if (stage > 0) predicate.addProperty("pull", stage == 1 ? 0.65F : 0.9F);
            var override = new com.google.gson.JsonObject();
            override.add("predicate", predicate);
            override.addProperty("model", "minecraft-redux:item/" + name);
            overrides.add(override);
        }
        base.add("overrides", overrides);
        gen.output.accept(MinecraftRedux.id("item/compound_bow"), () -> base);
    }
}
