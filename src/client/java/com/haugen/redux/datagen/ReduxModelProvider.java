package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.blackbronze.BlackBronzeContent;
import com.haugen.redux.content.titanium.TitaniumContent;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.TreeContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxItems;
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
        gen.createTrivialCube(DropBlocks.THATCH);
        for (var block : List.of(com.haugen.redux.content.biome.ThemedBlocks.YELLOW_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.RED_MOSS,
                com.haugen.redux.content.biome.ThemedBlocks.SMOOTH_BASALT_IRON_ORE,
                ReduxBlocks.SILVER_ORE,
                ReduxBlocks.DEEPSLATE_SILVER_ORE,
                ReduxBlocks.DEEPSLATE_TITANIUM_ORE)) gen.createTrivialCube(block);
        for (var block : List.of(com.haugen.redux.content.biome.ThemedBlocks.YELLOW_SHRUB,
                com.haugen.redux.content.biome.ThemedBlocks.ORANGE_SHRUB,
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
        gen.createCrossBlock(DropBlocks.GOLDEN_GRASS, BlockModelGenerators.TintState.NOT_TINTED);
        gen.skipAutoItemBlock(DropBlocks.GOLDEN_GRASS);
    }

    @Override
    public void generateItemModels(ItemModelGenerators gen) {
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(BlackBronzeContent.INGOT),
                TextureMapping.layer0(MinecraftRedux.id("item/steel/steel_ingot")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(BlackBronzeContent.SWORD),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/iron_sword")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(BlackBronzeContent.PICKAXE),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/iron_pickaxe")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(BlackBronzeContent.AXE),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/iron_axe")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(BlackBronzeContent.SHOVEL),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/iron_shovel")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(BlackBronzeContent.HOE),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/iron_hoe")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(TitaniumContent.SWORD),
                TextureMapping.layer0(MinecraftRedux.id("item/titanium/titanium_sword")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(TitaniumContent.PICKAXE),
                TextureMapping.layer0(MinecraftRedux.id("item/titanium/titanium_pickaxe")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(TitaniumContent.AXE),
                TextureMapping.layer0(MinecraftRedux.id("item/titanium/titanium_axe")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(TitaniumContent.SHOVEL),
                TextureMapping.layer0(MinecraftRedux.id("item/titanium/titanium_shovel")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(TitaniumContent.HOE),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/diamond_hoe")), gen.output);
        for (var item : List.of(TitaniumContent.RAW, TitaniumContent.INGOT)) {
            String texture = item == TitaniumContent.RAW ? "raw_titanium" : "titanium";
            ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(item),
                    TextureMapping.layer0(MinecraftRedux.id("item/titanium/" + texture)), gen.output);
        }
        for (var item : List.of(TitaniumContent.HELMET, TitaniumContent.CHESTPLATE,
                TitaniumContent.LEGGINGS, TitaniumContent.BOOTS)) {
            String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
            ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(item),
                    TextureMapping.layer0(MinecraftRedux.id("item/titanium/" + name)), gen.output);
        }
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.WHITE_ROOT.get()),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("block/hanging_roots")), gen.output);
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.ENDER_QUARTZ.get()),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/quartz")), gen.output);
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.CLOTH.get()),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("block/white_wool")), gen.output);
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.ASH.get()),
                TextureMapping.layer0(MinecraftRedux.id("item/ash")), gen.output);
        for (var item : List.of(ReduxItems.RAW_SILVER.get(), ReduxItems.SILVER_INGOT.get())) {
            ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(item),
                    TextureMapping.layer0(MinecraftRedux.id("item/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath())), gen.output);
        }
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.ALLIGATOR_SCUTE.get()),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/turtle_scute")), gen.output);
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.PADDED_SHIELD_TEMPLATE.get()),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/netherite_upgrade_smithing_template")), gen.output);
        var paddedShieldModel = new com.google.gson.JsonObject();
        paddedShieldModel.addProperty("parent", "minecraft:item/shield");
        var blocking = new com.google.gson.JsonObject();
        var predicate = new com.google.gson.JsonObject();
        predicate.addProperty("blocking", 1);
        blocking.add("predicate", predicate);
        blocking.addProperty("model", "minecraft:item/shield_blocking");
        var overrides = new com.google.gson.JsonArray();
        overrides.add(blocking);
        paddedShieldModel.add("overrides", overrides);
        gen.output.accept(MinecraftRedux.id("item/padded_shield"), () -> paddedShieldModel);
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.DOGWHISTLE.get()),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/goat_horn")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(ReduxItems.GLIDER.get()),
                TextureMapping.layer0(ResourceLocation.withDefaultNamespace("item/elytra")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(com.haugen.redux.content.steel.SteelContent.MATTOCK),
                TextureMapping.layer0(MinecraftRedux.id("item/steel/steel_mattock")), gen.output);
        ModelTemplates.FLAT_HANDHELD_ITEM.create(ModelLocationUtils.getModelLocation(com.haugen.redux.content.steel.SteelContent.SCYTHE),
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
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(DropBlocks.GOLDEN_GRASS.asItem()),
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
