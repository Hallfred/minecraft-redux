package com.haugen.redux.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
        var featureTags = registry.equals(net.minecraft.core.registries.Registries.BIOME)
                ? placedFeatureTags(mod.getRootPaths()) : Map.<ResourceLocation, Collection<ResourceLocation>>of();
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
                        JsonElement data = JsonParser.parseReader(reader);
                        if (registry.equals(net.minecraft.core.registries.Registries.BIOME)) {
                            expandFeatureTags(data.getAsJsonObject().getAsJsonArray("features"), featureTags);
                        }
                        T value = codec.parse(ops, data).getOrThrow(message ->
                                new IllegalStateException("Invalid authored " + directory + " " + id + " in " + file + ": " + message));
                        context.register(ResourceKey.create(registry, id), value);
                    }
                }
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot read authored worldgen from " + folder, exception);
            }
        }
    }

    private static Map<ResourceLocation, Collection<ResourceLocation>> placedFeatureTags(List<java.nio.file.Path> roots) {
        var info = new PackLocationInfo("redux-bootstrap", Component.literal("Redux"), PackSource.BUILT_IN, Optional.empty());
        var packs = roots.stream().<net.minecraft.server.packs.PackResources>map(root -> new PathPackResources(info, root)).toList();
        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, packs)) {
            return new TagLoader<ResourceLocation>(Optional::of, "tags/worldgen/placed_feature").loadAndBuild(resources);
        }
    }

    private static void expandFeatureTags(JsonArray steps, Map<ResourceLocation, Collection<ResourceLocation>> tags) {
        // Vanilla's bootstrap checks feature order before named sets can be bound.
        for (int i = 0; i < steps.size(); i++) {
            if (!steps.get(i).isJsonPrimitive()) continue;
            String reference = steps.get(i).getAsString();
            if (!reference.startsWith("#")) continue;
            var members = tags.get(ResourceLocation.parse(reference.substring(1)));
            if (members == null) throw new IllegalStateException("Unknown placed feature tag " + reference);
            JsonArray entries = new JsonArray();
            members.forEach(id -> entries.add(id.toString()));
            steps.set(i, entries);
        }
    }
}
