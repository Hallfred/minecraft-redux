package com.haugen.redux.mobs.fabric.platform;

import net.minecraft.network.syncher.EntityDataSerializer;

import net.minecraft.network.syncher.EntityDataSerializers;

public final class EntitySerializers implements com.haugen.redux.mobs.platform.EntitySerializers
{
	@Override
	public void register(String id, EntityDataSerializer<?> serializer) {

		EntityDataSerializers.registerSerializer(serializer);

	}
}
