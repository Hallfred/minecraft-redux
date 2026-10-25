package com.haugen.redux.compat.platform;

import java.util.ServiceLoader;

public final class PlatformHooks {
    public static final ProcessorTypes PROCESSOR_TYPES = load(ProcessorTypes.class);
    public static final BiomeModifications BIOME_MODIFICATIONS = load(BiomeModifications.class);
    public static final EntitySerializers ENTITY_SERIALIZERS = load(EntitySerializers.class);

    public static <T> T load(Class<T> service) {
        return ServiceLoader.load(service)
                .findFirst()
                .orElseThrow(() -> new NullPointerException("No implementation found for " + service.getName()));
    }
}
