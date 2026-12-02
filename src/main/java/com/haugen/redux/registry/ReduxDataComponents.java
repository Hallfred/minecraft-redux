package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ReduxDataComponents {
    public static final DataComponentType<Integer> MENDING_REPAIR_TICKS = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            MinecraftRedux.id("mending_repair_ticks"),
            DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, 1199))
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build()
    );

    private ReduxDataComponents() {
    }

    public static void register() {
    }
}