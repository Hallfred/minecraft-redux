package com.haugen.redux.compat.platform;

import net.minecraft.network.syncher.EntityDataSerializer;

public interface EntitySerializers {
    void register(String id, EntityDataSerializer<?> serializer);
}
