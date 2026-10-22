package com.haugen.redux.client;

import com.haugen.redux.entity.EndEnderman;
import com.haugen.redux.client.entity.base.BaseCreeperRenderer;
import net.fabricmc.api.ClientModInitializer;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.AlligatorEntity;
import com.haugen.redux.entity.ReduxEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MinecraftReduxClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		com.haugen.redux.client.spear.SpearRendering.register();
		net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
				com.haugen.redux.block.ReduxBlocks.DRIED_GHAST, net.minecraft.client.renderer.RenderType.cutout());
		com.haugen.redux.client.nautilus.NautilusLayers.register();
		EntityRendererRegistry.register(ReduxEntities.NAUTILUS, com.haugen.redux.client.nautilus.NautilusRenderer::new);
		EntityRendererRegistry.register(ReduxEntities.ZOMBIE_NAUTILUS, com.haugen.redux.client.nautilus.ZombieNautilusRenderer::new);
		net.minecraft.client.gui.screens.MenuScreens.register(com.haugen.redux.nautilus.NautilusContent.MENU,
				com.haugen.redux.client.nautilus.NautilusInventoryScreen::new);
		EntityRendererRegistry.register(ReduxEntities.ALLIGATOR,
				context -> new GeoEntityRenderer<AlligatorEntity>(
						context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("alligator"))));
		EntityRendererRegistry.register(ReduxEntities.END_ENDERMAN,
				context -> new GeoEntityRenderer<EndEnderman>(
						context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("end_enderman"))));
		EntityRendererRegistry.register(ReduxEntities.OCEAN_CREEPER,
				BaseCreeperRenderer::new);
	}
}
