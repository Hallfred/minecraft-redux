package com.haugen.redux.mixin.mobs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.CustomSpawner;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(ServerLevel.class)
public interface ServerWorldAccessor {
    @Accessor("customSpawners")
    List<CustomSpawner> getSpawners();

    @Accessor("customSpawners")
    @Final
    @Mutable
    void setSpawners(List<CustomSpawner> spawners);
}
