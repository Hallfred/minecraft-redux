package com.haugen.redux.compat.version;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;

public class VersionedInteractionResult {
    public static InteractionResult success(Entity entity) {
        return VersionedEntity.success(entity);
    }
}
