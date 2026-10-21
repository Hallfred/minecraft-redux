package com.haugen.redux.client;

import com.haugen.redux.entity.EndEnderman;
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
		EntityRendererRegistry.register(ReduxEntities.ALLIGATOR,
				context -> new GeoEntityRenderer<AlligatorEntity>(
						context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("alligator"))));
		EntityRendererRegistry.register(ReduxEntities.END_ENDERMAN,
				context -> new GeoEntityRenderer<EndEnderman>(
						context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("end_enderman"))));
	}
}