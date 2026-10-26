package com.haugen.redux.entity.event;

import com.haugen.redux.compat.version.VersionedEntityType;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.event.entity.EntitySpawnEvent;
import com.haugen.redux.registry.FriendsAndFoesEntityTypes;

public final class IllusionerOnEntitySpawn {
    public static boolean handleEntitySpawn(EntitySpawnEvent event) {
        return OnEntitySpawn.handleOnEntitySpawn(
                event,
                VersionedEntityType.ILLUSIONER,
                FriendsAndFoesEntityTypes.ILLUSIONER.get(),
                FriendsAndFoes.getConfig().replaceVanillaIllusioner
        );
    }
}
