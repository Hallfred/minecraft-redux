package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.Codec;
import java.util.UUID;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ReduxDataComponents {
    // Kept for decoding stacks saved while passive repair was available.
    private static final DataComponentType<Integer> MENDING_REPAIR_TICKS = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            MinecraftRedux.id("mending_repair_ticks"),
            DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, 1199))
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build()
    );
    public static final DataComponentType<UUID> VILLAGE_PROPERTY = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, MinecraftRedux.id("village_property"),
            DataComponentType.<UUID>builder().persistent(UUIDUtil.CODEC)
                    .networkSynchronized(UUIDUtil.STREAM_CODEC).build());
    public static final DataComponentType<Boolean> TARNISHED = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, MinecraftRedux.id("tarnished"),
            DataComponentType.<Boolean>builder().persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL).build());

    private ReduxDataComponents() {
    }

    public static void register() {
    }
}
