package com.haugen.redux.compat.platform.fabric;

import com.haugen.redux.MinecraftRedux;

public final class PlatformCompat implements com.haugen.redux.compat.platform.PlatformCompat {
    @Override
    public void setupPlatformModCompat() {
        String modId = "";

        try {
            modId = "trinkets";

        } catch (Throwable e) {
            MinecraftRedux.LOGGER.error("Failed to setup compat with {}", modId);
            e.printStackTrace();
        }
    }
}
