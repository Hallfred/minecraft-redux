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
