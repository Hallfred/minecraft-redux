package com.haugen.redux.registry;

import com.haugen.redux.compat.platform.PlatformHooks;
import com.haugen.redux.entity.pose.ReduxEntityPose;
import net.minecraft.network.syncher.EntityDataSerializer;

/**
 * @see net.minecraft.network.syncher.EntityDataSerializers
 */
public class ReduxEntityDataSerializers {
    public static final EntityDataSerializer<ReduxEntityPose> ENTITY_POSE = EntityDataSerializer.forValueType(ReduxEntityPose.STREAM_CODEC);

    public static void init() {
        PlatformHooks.ENTITY_SERIALIZERS.register("entity_pose", ENTITY_POSE);
    }
}
