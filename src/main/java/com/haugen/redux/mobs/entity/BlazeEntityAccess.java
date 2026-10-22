package com.haugen.redux.mobs.entity;

import com.haugen.redux.mobs.mixin.BlazeEntityMixin;
import org.jetbrains.annotations.Nullable;

/**
 * @see BlazeEntityMixin
 */
public interface BlazeEntityAccess
{
	void friendsandfoes_setWildfire(WildfireEntity wildfire);

	@Nullable
	WildfireEntity friendsandfoes_getWildfire();
}
