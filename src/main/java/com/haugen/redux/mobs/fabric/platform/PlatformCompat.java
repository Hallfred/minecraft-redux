package com.haugen.redux.mobs.fabric.platform;

import com.haugen.redux.mobs.FriendsAndFoes;

public final class PlatformCompat implements com.haugen.redux.mobs.platform.PlatformCompat
{
	@Override
	public void setupPlatformModCompat() {
		String modId = "";

		try {
			modId = "trinkets";

		} catch (Throwable e) {
			FriendsAndFoes.getLogger().error("Failed to setup compat with " + modId);
			e.printStackTrace();
		}
	}
}
