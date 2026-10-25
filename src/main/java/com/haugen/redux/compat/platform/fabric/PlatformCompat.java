package com.haugen.redux.compat.platform.fabric;

import com.haugen.redux.content.mobs.FriendsAndFoes;

public final class PlatformCompat implements com.haugen.redux.compat.platform.PlatformCompat {
    @Override
    public void setupPlatformModCompat() {
        String modId = "";

        try {
            modId = "trinkets";

        } catch (Throwable e) {
            FriendsAndFoes.getLogger().error("Failed to setup compat with {}", modId);
            e.printStackTrace();
        }
    }
}
