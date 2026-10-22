package com.haugen.redux.mobs.entity;

import com.haugen.redux.mobs.mixin.AbstractBoatMixin;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * @see AbstractBoatMixin
 */
public interface BoatEntityAccess
{
	void friendsandfoes$setTentaclePull(@Nullable Vec3 tentaclePull);
}
