package com.haugen.redux.registry;

import net.minecraft.SharedConstants;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Mod entities have no entries in Mojang's vanilla data-fixer schema. */
public final class EntityTypeRegistration {
    private EntityTypeRegistration() {}

    public static <T extends Entity> EntityType<T> build(EntityType.Builder<T> builder, String id) {
        boolean checkSchema = SharedConstants.CHECK_DATA_FIXER_SCHEMA;
        try {
            SharedConstants.CHECK_DATA_FIXER_SCHEMA = false;
            return builder.build(id);
        } finally {
            SharedConstants.CHECK_DATA_FIXER_SCHEMA = checkSchema;
        }
    }
}
