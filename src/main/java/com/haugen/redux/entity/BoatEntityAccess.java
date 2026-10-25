package com.haugen.redux.entity;

import com.haugen.redux.mixin.mobs.AbstractBoatMixin;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * @see AbstractBoatMixin
 */
public interface BoatEntityAccess {
    void friendsandfoes$setTentaclePull(@Nullable Vec3 tentaclePull);
}
