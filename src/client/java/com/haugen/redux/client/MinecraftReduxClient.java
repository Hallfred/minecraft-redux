package com.haugen.redux.client;

import net.fabricmc.api.ClientModInitializer;

public class MinecraftReduxClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		com.haugen.redux.client.atmosphere.AtmosphereConfig config =
            com.haugen.redux.client.atmosphere.AtmosphereConfig.INSTANCE;
        com.haugen.redux.MinecraftRedux.LOGGER.info("Redux atmosphere loaded (enabled={})", config.enabled);
	}
}