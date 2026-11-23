package com.haugen.redux.mixin.mobs;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Shulker.class)
public interface ShulkerColorAccessor {
    @Accessor("DATA_COLOR_ID")
    static EntityDataAccessor<Byte> redux$colorId() {
        throw new AssertionError();
    }
}
