package com.haugen.redux.util;

import com.haugen.redux.mixin.mobs.ServerWorldAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.CustomSpawner;

import java.util.ArrayList;
import java.util.List;

public final class ServerWorldSpawnersUtil {
    private ServerWorldSpawnersUtil() {
    }

    public static void register(ServerLevel world, CustomSpawner spawner) {
        List<CustomSpawner> spawnerList = new ArrayList<>(((ServerWorldAccessor) world).getSpawners());
        spawnerList.add(spawner);
        ((ServerWorldAccessor) world).setSpawners(spawnerList);
    }
}
