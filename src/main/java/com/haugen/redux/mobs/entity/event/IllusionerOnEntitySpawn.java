package com.haugen.redux.mobs.entity.event;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.mobs.events.entity.EntitySpawnEvent;
import com.haugen.redux.mobs.init.FriendsAndFoesEntityTypes;
import com.haugen.redux.mobs.versions.VersionedEntityType;

public final class IllusionerOnEntitySpawn
{
	public static boolean handleEntitySpawn(EntitySpawnEvent event) {
		return OnEntitySpawn.handleOnEntitySpawn(
			event,
			VersionedEntityType.ILLUSIONER,
			FriendsAndFoesEntityTypes.ILLUSIONER.get(),
			FriendsAndFoes.getConfig().replaceVanillaIllusioner
		);
	}
}
