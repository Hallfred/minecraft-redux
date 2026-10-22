package com.haugen.redux.mobs.fabric.platform;

import net.fabricmc.loader.api.FabricLoader;

public final class PlatformHelper implements com.haugen.redux.mobs.platform.PlatformHelper
{
	@Override
	public boolean isModLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}
}
