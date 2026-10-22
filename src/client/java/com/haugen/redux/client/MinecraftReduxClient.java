package com.haugen.redux.client;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.client.entity.base.BaseCreeperRenderer;
import com.haugen.redux.client.nautilus.NautilusRendering;
import com.haugen.redux.client.spear.SpearRendering;
import com.haugen.redux.entity.AlligatorEntity;
import com.haugen.redux.entity.EndEnderman;
import com.haugen.redux.entity.ReduxEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MinecraftReduxClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SpearRendering.register();
		BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.DRIED_GHAST, RenderType.cutout());
		NautilusRendering.register();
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
