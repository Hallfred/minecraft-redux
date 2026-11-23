package com.haugen.redux.entity;

import com.haugen.redux.registry.ReduxEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.Level;

public final class Muskox extends Cow {
    public Muskox(EntityType<? extends Muskox> type, Level level) {
        super(type, level);
    }

    @Override
    public Muskox getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return ReduxEntities.MUSKOX.create(level);
    }
}
