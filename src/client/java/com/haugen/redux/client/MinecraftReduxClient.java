package com.haugen.redux.client;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.client.content.mobs.MobsRendering;
import com.haugen.redux.client.content.spear.SpearRendering;
import com.haugen.redux.client.entity.base.BaseCreeperRenderer;
import com.haugen.redux.client.entity.nautilus.NautilusRendering;
import com.haugen.redux.client.entity.renderer.HerobrineRenderer;
import com.haugen.redux.client.entity.renderer.ReduxSquidRenderer;
import com.haugen.redux.content.plant.ReduxPlants;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.content.wood.WoodSet;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxEntities;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.GrassColor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MinecraftReduxClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (var set : java.util.List.of(com.haugen.redux.block.ReduxBlocks.OLIVE, com.haugen.redux.block.ReduxBlocks.CYPRESS)) {
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutoutMipped(), set.leaves);
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), set.sapling, set.pottedSapling,
                    set.blocks.get(set.name + "_door"), set.blocks.get(set.name + "_trapdoor"));
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), com.haugen.redux.block.ReduxBlocks.CATTAIL.get(), com.haugen.redux.block.ReduxBlocks.DESERT_GRASS.get(), com.haugen.redux.block.ReduxBlocks.SCORCHED_GRASS.get(), com.haugen.redux.block.ReduxBlocks.LAVENDER.get());
        BlockRenderLayerMap.INSTANCE.putBlock(com.haugen.redux.block.ReduxBlocks.SNAPDRAGON.get(), RenderType.cutout());
        com.haugen.redux.block.ReduxBlocks.SUCCULENTS.forEach(plant -> BlockRenderLayerMap.INSTANCE.putBlock(plant.get(), RenderType.cutout()));
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream().filter(block -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft-redux") && block instanceof net.minecraft.world.level.block.FlowerPotBlock).forEach(block -> BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout()));
        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> level != null && pos != null
                ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor(), com.haugen.redux.block.ReduxBlocks.CATTAIL.get());
        ColorProviderRegistry.ITEM.register((stack, tint) -> tint == 0 ? GrassColor.getDefaultColor() : -1, com.haugen.redux.block.ReduxBlocks.CATTAIL.get().asItem());

        MobsRendering.register();
        EntityRendererRegistry.register(ReduxEntities.BASS, com.haugen.redux.client.entity.renderer.BassRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.CATFISH, com.haugen.redux.client.entity.renderer.CatfishRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.LIZARD, com.haugen.redux.client.entity.renderer.LizardRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.LIZARD_TAIL, com.haugen.redux.client.entity.renderer.LizardTailRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.TORTOISE, com.haugen.redux.client.entity.renderer.TortoiseRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.VULTURE, com.haugen.redux.client.entity.renderer.VultureRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.HEROBRINE, HerobrineRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.PALM_LEAVES, RenderType.cutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.PALM_SAPLING, RenderType.cutout());
        for (var set : WoodContent.sets()) {
            set.shapes().forEach((shape, block) -> {
                if (shape == WoodSet.Shape.DOOR || shape == WoodSet.Shape.TRAPDOOR) {
                    BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout());
                }
            });
        }
        ReduxSquidRenderer.register();
        for (var block : java.util.List.of(ReduxBlocks.COCONUT_CROP,
                ReduxPlants.GOLDEN_GRASS,
                ReduxPlants.PRICKLY_PEAR,
                ReduxPlants.GRAPEVINE
        )) {
            BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout());
        }
        ColorProviderRegistry.BLOCK.register(
                (state, world, pos, index) -> 0xD6B85A, ReduxPlants.GOLDEN_GRASS);
        ColorProviderRegistry.BLOCK.register(
                (state, world, pos, index) -> 0x5C8F40, ReduxPlants.GRAPEVINE);
        ColorProviderRegistry.ITEM.register(
                (stack, index) -> 0xD6B85A, ReduxPlants.GOLDEN_GRASS.asItem());
        SpearRendering.register();
        BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.DRIED_GHAST, RenderType.cutout());
        NautilusRendering.register();
        EntityRendererRegistry.register(ReduxEntities.ALLIGATOR,
                context -> new GeoEntityRenderer<>(
                        context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("alligator"))));
        EntityRendererRegistry.register(ReduxEntities.END_ENDERMAN,
                context -> new GeoEntityRenderer<>(
                        context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("end_enderman"))));
        EntityRendererRegistry.register(ReduxEntities.OCEAN_CREEPER,
                BaseCreeperRenderer::new);
    }
}
