package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.particle.GeyserBaseParticleOptions;
import com.haugen.redux.particle.GeyserParticleOptions;
import com.mojang.serialization.MapCodec;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.function.Function;

/**
 * @see ParticleTypes
 */
public final class ReduxParticleTypes {
    public static final ResourcefulRegistry<ParticleType<?>> PARTICLE_TYPES = ResourcefulRegistries.create(BuiltInRegistries.PARTICLE_TYPE, MinecraftRedux.MOD_ID);

    public static final RegistryEntry<SimpleParticleType> TOTEM_OF_FREEZING = PARTICLE_TYPES.register("totem_of_freezing", () -> new SimpleParticleType(false));
    public static final RegistryEntry<SimpleParticleType> TOTEM_OF_ILLUSION = PARTICLE_TYPES.register("totem_of_illusion", () -> new SimpleParticleType(false));
    public static final RegistryEntry<SimpleParticleType> FIREFLY = PARTICLE_TYPES.register("firefly", () -> new SimpleParticleType(false));
    public static final RegistryEntry<ParticleType<GeyserParticleOptions>> GEYSER =
            register("geyser", GeyserParticleOptions::codec, GeyserParticleOptions::streamCodec);
    public static final RegistryEntry<ParticleType<GeyserParticleOptions>> GEYSER_PLUME =
            register("geyser_plume", GeyserParticleOptions::codec, GeyserParticleOptions::streamCodec);
    public static final RegistryEntry<ParticleType<GeyserBaseParticleOptions>> GEYSER_BASE =
            register("geyser_base", GeyserBaseParticleOptions::codec, GeyserBaseParticleOptions::streamCodec);
    public static final RegistryEntry<ParticleType<GeyserBaseParticleOptions>> GEYSER_POOF =
            register("geyser_poof", GeyserBaseParticleOptions::codec, GeyserBaseParticleOptions::streamCodec);

    private static <T extends ParticleOptions> RegistryEntry<ParticleType<T>> register(
            String name,
            Function<ParticleType<T>, MapCodec<T>> codec,
            Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>> streamCodec) {
        return PARTICLE_TYPES.register(name, () -> new ParticleType<>(true) {
            @Override
            public MapCodec<T> codec() {
                return codec.apply(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodec.apply(this);
            }
        });
    }

    private ReduxParticleTypes() {
    }
}
