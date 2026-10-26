package com.haugen.redux.registry;

import com.haugen.redux.compat.platform.PlatformHooks;
import com.haugen.redux.entity.pose.FriendsAndFoesEntityPose;
import net.minecraft.network.syncher.EntityDataSerializer;

/**
 * @see net.minecraft.network.syncher.EntityDataSerializers
 */
public class FriendsAndFoesEntityDataSerializers {
    public static final EntityDataSerializer<FriendsAndFoesEntityPose> ENTITY_POSE = EntityDataSerializer.forValueType(FriendsAndFoesEntityPose.STREAM_CODEC);

    public static void init() {
        PlatformHooks.ENTITY_SERIALIZERS.register("entity_pose", ENTITY_POSE);
    }
}
