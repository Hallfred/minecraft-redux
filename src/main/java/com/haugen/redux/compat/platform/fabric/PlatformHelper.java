package com.haugen.redux.compat.platform.fabric;

import net.fabricmc.loader.api.FabricLoader;

public final class PlatformHelper implements com.haugen.redux.compat.platform.PlatformHelper {
    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }
}
