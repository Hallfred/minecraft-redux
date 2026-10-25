package com.haugen.redux.entity;

import com.haugen.redux.mixin.mobs.BlazeEntityMixin;
import org.jetbrains.annotations.Nullable;

/**
 * @see BlazeEntityMixin
 */
public interface BlazeEntityAccess {
    void friendsandfoes_setWildfire(WildfireEntity wildfire);

    @Nullable
    WildfireEntity friendsandfoes_getWildfire();
}
