package com.haugen.redux.datagen;

import com.google.gson.JsonParser;
import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

/** Binds the same authored worldgen JSON used in-game while Fabric builds its datagen registries. */
final class AuthoredWorldgenBootstrap {
    private AuthoredWorldgenBootstrap() {}

    static <T> void load(BootstrapContext<T> context, ResourceKey<? extends Registry<T>> registry,
                         Codec<T> codec, String directory, Set<ResourceLocation> javaEntries) {
        var ops = RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @Override public <E> java.util.Optional<RegistryOps.RegistryInfo<E>> lookup(ResourceKey<? extends Registry<? extends E>> key) {
                // Decoding needs the bootstrap's forward-reference getter; these registry owners are never used to encode.
                return java.util.Optional.of(new RegistryOps.RegistryInfo<>(new HolderOwner<>() {
                }, context.lookup(key), Lifecycle.stable()));
            }
        });
        Set<ResourceLocation> loaded = new HashSet<>();
        var mod = FabricLoader.getInstance().getModContainer(MinecraftRedux.MOD_ID).orElseThrow();
        for (var root : mod.getRootPaths()) {
            var folder = root.resolve("data/" + MinecraftRedux.MOD_ID + "/worldgen/" + directory);
            if (!Files.isDirectory(folder)) continue;
            try (var files = Files.walk(folder)) {
                for (var file : files.filter(path -> path.toString().endsWith(".json")).sorted().toList()) {
                    String name = folder.relativize(file).toString().replace('\\', '/');
                    var id = MinecraftRedux.id(name.substring(0, name.length() - 5));
                    if (javaEntries.contains(id)) continue;
                    if (!loaded.add(id)) throw new IllegalStateException("Duplicate authored " + directory + ": " + id);
                    try (var reader = Files.newBufferedReader(file)) {
                        T value = codec.parse(ops, JsonParser.parseReader(reader)).getOrThrow(message ->
                                new IllegalStateException("Invalid authored " + directory + " " + id + " in " + file + ": " + message));
                        context.register(ResourceKey.create(registry, id), value);
                    }
                }
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot read authored worldgen from " + folder, exception);
            }
        }
    }
}
